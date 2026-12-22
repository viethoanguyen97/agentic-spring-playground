package com.hovispace.javacommons.springkafka.producer;

import com.hovispace.javacommons.springkafka.config.KafkaHeaderNames;
import com.hovispace.javacommons.springkafka.entity.Greeting;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

@Component
public class GreetingKafkaProducer {

    private static final Logger LOGGER = LoggerFactory.getLogger(GreetingKafkaProducer.class);

    private final KafkaTemplate<String, Greeting> _kafkaTemplate;

    @Autowired
    public GreetingKafkaProducer(KafkaTemplate<String, Greeting> kafkaTemplate) {
        _kafkaTemplate = kafkaTemplate;
    }

    /** Sends a greeting under a new message id. */
    public CompletableFuture<SendResult<String, Greeting>> sendMessage(String topicName, Greeting greeting) {
        return sendMessage(topicName, greeting, UUID.randomUUID().toString());
    }

    /**
     * Sends a greeting with the given message id in the {@code message-id} header; the consumer ignores a second
     * delivery of the same id. The returned future completes exceptionally when the send fails.
     */
    public CompletableFuture<SendResult<String, Greeting>> sendMessage(
            String topicName, Greeting greeting, String messageId) {
        ProducerRecord<String, Greeting> record = new ProducerRecord<>(topicName, greeting);
        record.headers().add(KafkaHeaderNames.MESSAGE_ID, messageId.getBytes(StandardCharsets.UTF_8));

        // KafkaTemplate.send() returns a CompletableFuture. Log through whenComplete, but return the original
        // future so a failed send reaches the caller.
        // The template can also throw while it waits for metadata (the broker is unreachable): that becomes a
        // failed future too.
        CompletableFuture<SendResult<String, Greeting>> future;
        try {
            future = _kafkaTemplate.send(record);
        } catch (RuntimeException e) {
            future = CompletableFuture.failedFuture(e);
        }
        future.whenComplete((result, ex) -> {
            if (ex != null) {
                LOGGER.error("Unable to send message {}", greeting.getName(), ex);
            } else {
                LOGGER.info(
                        "Sent message {} with offset : {}",
                        greeting.getName(),
                        result.getRecordMetadata().offset());
            }
        });
        return future;
    }
}
