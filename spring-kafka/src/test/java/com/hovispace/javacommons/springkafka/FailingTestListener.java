package com.hovispace.javacommons.springkafka;

import com.hovispace.javacommons.springkafka.config.KafkaErrorHandlingConfiguration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.kafka.annotation.KafkaListener;

/**
 * Fails on purpose, so the error handling can be tested without a switch in production code.
 * {@code transient-*} payloads fail until the last allowed attempt; {@code permanent-*} payloads always fail.
 */
public class FailingTestListener {

    private final Map<String, AtomicInteger> _attempts = new ConcurrentHashMap<>();
    private final List<String> _succeeded = new CopyOnWriteArrayList<>();

    @KafkaListener(
            id = "failingTestListener",
            topics = KafkaTestConfiguration.ERROR_HANDLING_TOPIC,
            groupId = "error-handling-test",
            containerFactory = "kafkaListenerContainerFactory")
    public void listen(String payload) {
        int attempt =
                _attempts.computeIfAbsent(payload, key -> new AtomicInteger()).incrementAndGet();

        if (payload.startsWith("permanent-")) {
            throw new IllegalStateException("permanent failure " + payload);
        }
        if (payload.startsWith("transient-") && attempt < KafkaErrorHandlingConfiguration.MAX_ATTEMPTS) {
            throw new IllegalStateException("transient failure " + payload);
        }
        _succeeded.add(payload);
    }

    public int attempts(String payload) {
        AtomicInteger attempts = _attempts.get(payload);
        return attempts == null ? 0 : attempts.get();
    }

    public List<String> succeeded() {
        return List.copyOf(_succeeded);
    }
}
