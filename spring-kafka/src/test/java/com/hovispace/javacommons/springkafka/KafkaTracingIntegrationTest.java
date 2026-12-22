package com.hovispace.javacommons.springkafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.hovispace.javacommons.springkafka.producer.KafkaProducer;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

public class KafkaTracingIntegrationTest extends AbstractKafkaIntegrationTest {

    @Autowired
    private Tracer _tracer;

    @Autowired
    private KafkaProducer _kafkaProducer;

    @Autowired
    private TracingTestListener _listener;

    @Test
    public void test_that_the_trace_id_of_the_producer_reaches_the_consumer() throws Exception {
        String payload = "trace-" + UUID.randomUUID();
        Span span = _tracer.nextSpan().name("kafka-trace-test").start();
        try (Tracer.SpanInScope ignored = _tracer.withSpan(span)) {
            _kafkaProducer
                    .sendMessage(KafkaTestConfiguration.TRACING_TOPIC, payload)
                    .get(10, TimeUnit.SECONDS);
        } finally {
            span.end();
        }

        await().atMost(Duration.ofSeconds(30)).until(() -> _listener.traceIdOf(payload) != null);

        assertThat(_listener.traceIdOf(payload)).isEqualTo(span.context().traceId());
    }
}
