package com.hovispace.javacommons.springkafka;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.kafka.annotation.KafkaListener;

/**
 * Records the trace id that is current while a payload is handled, so a test can compare it with the producer's.
 * A missing span is stored as an empty string ({@link ConcurrentHashMap} takes no null values).
 */
public class TracingTestListener {

    private final Tracer _tracer;
    private final Map<String, String> _traceIds = new ConcurrentHashMap<>();

    public TracingTestListener(Tracer tracer) {
        _tracer = tracer;
    }

    @KafkaListener(
            id = "tracingTestListener",
            topics = KafkaTestConfiguration.TRACING_TOPIC,
            groupId = "tracing-test",
            containerFactory = "kafkaListenerContainerFactory")
    public void listen(String payload) {
        Span span = _tracer.currentSpan();
        _traceIds.put(payload, span == null ? "" : span.context().traceId());
    }

    /** The trace id seen for the payload, an empty string if there was no span, or null if it has not arrived. */
    public String traceIdOf(String payload) {
        return _traceIds.get(payload);
    }
}
