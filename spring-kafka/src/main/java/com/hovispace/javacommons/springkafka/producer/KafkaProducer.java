package com.hovispace.javacommons.springkafka.producer;

import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

@Component
public class KafkaProducer {

    private static final Logger LOGGER = LoggerFactory.getLogger(KafkaProducer.class);

    private final KafkaTemplate<String, String> _kafkaTemplate;

    @Autowired
    public KafkaProducer(KafkaTemplate<String, String> kafkaTemplate) {
        _kafkaTemplate = kafkaTemplate;
    }

    /**
     * Sends a message. The returned future completes exceptionally when the send fails, so the caller can react;
     * the failure is logged as well.
     */
    public CompletableFuture<SendResult<String, String>> sendMessage(String topicName, String message) {
        return logOutcome(() -> _kafkaTemplate.send(topicName, message), message);
    }

    public CompletableFuture<SendResult<String, String>> sendMessageToPartition(
            String topicName, String message, int partition) {
        return logOutcome(() -> _kafkaTemplate.send(topicName, partition, null, message), message);
    }

    // Logs through whenComplete but returns the original future, so a failed send reaches the caller.
    // The template can also throw while it waits for metadata (the broker is unreachable): that becomes a failed future
    // too.
    private static CompletableFuture<SendResult<String, String>> logOutcome(
            Supplier<CompletableFuture<SendResult<String, String>>> send, String message) {
        CompletableFuture<SendResult<String, String>> future;
        try {
            future = send.get();
        } catch (RuntimeException e) {
            future = CompletableFuture.failedFuture(e);
        }
        future.whenComplete((result, ex) -> {
            if (ex != null) {
                LOGGER.error("Unable to send message {}", message, ex);
            } else {
                LOGGER.info(
                        "Sent message {} with offset : {}",
                        message,
                        result.getRecordMetadata().offset());
            }
        });
        return future;
    }
}
