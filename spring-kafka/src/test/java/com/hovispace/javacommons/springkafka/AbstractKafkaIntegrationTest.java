package com.hovispace.javacommons.springkafka;

import org.springframework.boot.micrometer.tracing.test.autoconfigure.AutoConfigureTracing;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.kafka.KafkaContainer;

/**
 * Base class of every Kafka integration test: one broker and one Spring context for all of them.
 *
 * <p>The container is started once per JVM (Testcontainers removes it at exit). {@code @Testcontainers} and
 * {@code @Container} are not used on purpose: they would stop the broker after the first test class while
 * Spring still caches a context that points at it. Subclasses must not add {@code @MockitoBean}, {@code @Import}
 * or {@code @DirtiesContext}: a second context would put a second member in each consumer group, and one of the
 * two would never get a message.
 *
 * <p>{@code @AutoConfigureTracing} sits here, never on a subclass: Boot replaces the tracer with a no-op in tests
 * unless it is given, and a subclass annotation would create a second context.
 */
@AutoConfigureTracing
@SpringBootTest(classes = {SpringKafkaApplication.class, KafkaTestConfiguration.class})
public abstract class AbstractKafkaIntegrationTest {

    protected static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");

    static {
        KAFKA.start();
    }

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("kafka.bootstrapAddress", KAFKA::getBootstrapServers);
    }
}
