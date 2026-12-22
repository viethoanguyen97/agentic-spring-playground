# spring-kafka

Kafka producer and consumer examples with JSON (Jackson) payloads.

- `KafkaProducerConfiguration`, `KafkaConsumerConfiguration`, `KafkaTopicConfiguration` read the
  broker address from `kafka.bootstrapAddress` (not Boot's `spring.kafka.*`: this module configures Kafka by hand).
- `KafkaProducer` / `KafkaConsumer` — string messages: plain, partitioned, filtered, with headers.
- `GreetingKafkaProducer` / `GreetingKafkaConsumer` — `Greeting` objects as JSON. The consumer keeps
  what it received (`getReceivedGreetings()`) so tests can check it.
- Listeners without a `containerFactory` use the bean named `kafkaListenerContainerFactory`.

The module depends on `spring-boot-starter-kafka`. Boot's `KafkaAutoConfiguration` backs off for the beans the
configuration classes define (`KafkaTemplate`, `ProducerFactory`, `KafkaAdmin`, `kafkaListenerContainerFactory`).
The consumer factories here are not beans, so Boot also creates a `ConsumerFactory` from `spring.kafka.*`. Nothing uses
it: do not inject it, because it ignores `kafka.bootstrapAddress`. There is no web server (no web dependency).
Runs with `java -jar target/spring-kafka-1.0-exec.jar`; it needs a broker at `kafka.bootstrapAddress`.

## Failing messages

- **Error handler:** `KafkaErrorHandlingConfiguration` defines one `DefaultErrorHandler` with a
  `DeadLetterPublishingRecoverer`. `KafkaConsumerConfiguration.newFactory` sets it on every listener container
  factory; a new factory must go through that helper. Retries are blocking: `MAX_ATTEMPTS` (3) deliveries in total,
  `RETRY_INTERVAL_MS` apart, then the record goes to the dead-letter topic with the cause in its headers
  (`KafkaHeaders.DLT_*`).
- **Why not `@RetryableTopic`:** blocking retries keep the order within a partition and need no extra retry topics.
  The cost is that a failing record holds its partition for the length of the backoff.
- **Dead-letter topics** are `<topic>-dlt` (the framework default; `KafkaTopicConfiguration.DLT_SUFFIX`, checked by
  `KafkaErrorHandlingConfigurationUnitTest`). The recoverer writes to the same partition number as the source record,
  so every `NewTopic` for a DLT has at least as many partitions as its source topic (`partitioned-dlt` has 6).
  Add a DLT bean when you add a topic.
- **Malformed JSON:** the greeting value deserializer is wrapped in `ErrorHandlingDeserializer`. A
  `DeserializationException` is not retried and the DLT record holds the original bytes. That needs the `byte[]`
  template (`deadLetterKafkaTemplate`). The recoverer's template map is a `LinkedHashMap` and the first key assignable
  from the value's class wins, so `byte[]` stays first. Injections stay unambiguous because they differ in generics; do
  not make the `byte[]` template `@Primary`.
- **Idempotent consumer:** the producer sends a `message-id` header (`KafkaHeaderNames.MESSAGE_ID`, the `Greeting`
  payload does not change). `GreetingKafkaConsumer` skips an id the `ProcessedMessageStore` already has, and marks an
  id only after the work succeeded, so a retry is not skipped. A message without an id is always processed.
  `InMemoryProcessedMessageStore` is bounded (`kafka.processed-ids.capacity`, oldest forgotten first), forgets on
  restart and works per JVM: a real service needs a persistent store shared by all instances.
- **Producers** return the `CompletableFuture`. A failed send completes it exceptionally and is still logged; an
  exception the template throws (no broker for `max.block.ms`) becomes a failed future too.
  `SpringKafkaApplication` waits for its sends before it closes the context.

## Tests

All Kafka integration tests extend `AbstractKafkaIntegrationTest`: one Testcontainers broker (`apache/kafka`) for the
JVM, started in a static block, and one Spring context. Do not use `@Testcontainers`/`@Container` (they stop the
broker while Spring caches a context pointing at it), and do not add `@MockitoBean`, `@Import` or `@DirtiesContext`
to these classes: a second context puts a second member in each consumer group and one of them never gets a message.
Use unique payloads per test, since the context and topics are shared. Docker must be running. Assert on consumers
with Awaitility, never `Thread.sleep`.

Test-only listeners (`FailingTestListener`) are beans of `KafkaTestConfiguration` (`@TestConfiguration`), never
`@Component`, so the production scan does not find them.

## Observability (ADR 0006)

- Tracing comes from `spring-boot-starter-opentelemetry`. There is no web server, so no Actuator endpoints.
- Boot's `spring.kafka.*.observation-enabled` does nothing here (the module builds its own beans). Observation is
  switched on by hand: `setObservationEnabled(true)` on each of the three templates in `KafkaProducerConfiguration` and
  on the container properties in `KafkaConsumerConfiguration.newFactory`. A new template or factory must do the same.
- `management.otlp.metrics.export.enabled=false` (no backend; otherwise metrics are pushed to localhost every minute).
- `KafkaTracingIntegrationTest` checks that the producer's trace id is current in `TracingTestListener`. In tests Boot
  uses a no-op tracer, so `AbstractKafkaIntegrationTest` carries `@AutoConfigureTracing` (never put it on a subclass).
- `SpringKafkaApplication.sendDemoMessages` closes the context and returns a status; `main` exits non-zero when a send failed.

## Pitfalls

- `KafkaTemplate.send()` returns `CompletableFuture`; `ListenableFuture` is gone.
- Consumer configs take **Deserializer** classes (`StringDeserializer`), producer configs **Serializer** classes.
- A deserializer *instance* goes to the `DefaultKafkaConsumerFactory` constructor, not into the config map.
- JSON payload classes need a no-arg constructor. The `Greeting` deserializer ignores type headers
  (`useHeadersIfPresent=false`), so no trusted-packages setup is needed.
- Consumers read from `earliest`, so a test that sends before the listener is assigned still sees the message.
