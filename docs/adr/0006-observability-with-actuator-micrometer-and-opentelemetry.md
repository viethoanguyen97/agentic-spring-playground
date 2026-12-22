# 0006. Add observability with Actuator, Micrometer and OpenTelemetry

- Status: Accepted
- Date: 2026-12-22
- Issue: #90

## Context
No module can say whether it is healthy or let an operator follow one request: no module has Actuator
(`/actuator/health` returns 404), and there are no metrics, traces or structured logs. The two modules that tell
the most realistic story are `spring-testing` (a REST API on JPA/H2) and `spring-kafka` (producers and listeners
with hand-built templates and container factories, no web server). Versions come from the Spring Boot BOM and the
root POM must not change. There is no hosted backend (no Prometheus server, no collector, no dashboards), and CI runs
integration tests on the runner's Docker.

## Decision
- **`spring-testing`** adds `org.springframework.boot:spring-boot-starter-actuator`,
  `org.springframework.boot:spring-boot-starter-opentelemetry` and `io.micrometer:micrometer-registry-prometheus`
  (runtime), all versioned by the Boot BOM.
  - Only `health` is exposed over HTTP (Boot's default, left unset). `prometheus` is exposed only by adding it to
    `management.endpoints.web.exposure.include`.
  - Liveness and readiness probes are on (`management.endpoint.health.probes.enabled=true`). Readiness includes the
    database (`management.endpoint.health.group.readiness.include=readinessState,db`); liveness does not, so a
    database outage takes the instance out of rotation without restarting it.
  - One business metric: the counter `employees.registered` (Prometheus `employees_registered_total`; `_created` is reserved by the Prometheus format), incremented by
    `EmployeeServiceImpl.createEmployee` through a constructor-injected `MeterRegistry`.
  - Logs are plain text by default and ECS JSON with `logging.structured.format.console=ecs`. Both carry the trace id
    from Micrometer Tracing.
- **`spring-kafka`** adds `spring-boot-starter-opentelemetry` only (no Actuator: there is no web server).
  Observation is switched on in the module's own configuration: `KafkaTemplate.setObservationEnabled(true)` on all
  three templates and `ContainerProperties.setObservationEnabled(true)` in `KafkaConsumerConfiguration.newFactory`,
  so the trace context travels in the record headers (W3C `traceparent`) from producer to listener. Boot's
  `spring.kafka.*.observation-enabled` properties do not apply, because the module builds these beans itself.
- Both modules set `management.otlp.metrics.export.enabled=false` (the OpenTelemetry starter otherwise pushes
  metrics to `localhost` every minute) and `management.tracing.sampling.probability=1.0`. No span exporter endpoint
  is configured.
- An ArchUnit rule in `CodingConventionsUnitTest` forbids `System.out`, `System.err` and `Throwable.printStackTrace`
  in production code, so logs go through SLF4J and carry the trace id.
- Tests: `@SpringBootTest` integration tests in `spring-testing` for probes, exposure defaults, Prometheus and JSON
  logs; a Testcontainers integration test in `spring-kafka` (extends `AbstractKafkaIntegrationTest`) that compares
  the producer's trace id with the one the listener sees. Boot switches tracing and metrics export off in tests, so
  these tests opt back in with `@AutoConfigureTracing` / `@AutoConfigureMetrics` (test-scoped
  `spring-boot-micrometer-tracing-test` / `spring-boot-micrometer-metrics-test`).

## Alternatives considered
- Micrometer Tracing with Brave — works too, but Boot 4 offers a single OpenTelemetry starter, and OpenTelemetry is
  the vendor-neutral standard for the later collector/backend step.
- OpenTelemetry Java agent — no code or dependency, but it hides the wiring this playground wants to show and is
  awkward to use in tests.
- Exposing all Actuator endpoints by default — convenient locally, but leaks environment, beans and heap dumps.
- Logstash or GELF JSON format — also supported by Boot; ECS is the most widely understood field set.

## Consequences
- An operator can probe, scrape and correlate logs without code changes; production endpoints stay closed until
  configured.
- Two more starters on the classpath slow context start a little. Observation adds headers to every Kafka record.
- Tests that need real metrics or traces must carry the opt-in annotations; without them the tracer is a no-op and
  the Prometheus registry is absent, which looks like a bug but is Boot's test default.
- Watch for outbound OTLP connection attempts to `localhost` after a Boot upgrade (new exporters default on).
- A backend (collector, Prometheus, dashboards) is a separate decision.
