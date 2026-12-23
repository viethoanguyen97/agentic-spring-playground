package com.hovispace.javacommons.springkafka.config;

import com.hovispace.javacommons.springkafka.entity.Greeting;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * One error handler for every listener container: a failing record is retried in place (blocking, so the order
 * within the partition is kept) and then published to its dead-letter topic.
 */
@Configuration
public class KafkaErrorHandlingConfiguration {

    /** Total number of times a listener sees a failing record, the first delivery included. */
    public static final int MAX_ATTEMPTS = 3;

    public static final long RETRY_INTERVAL_MS = 500L;

    /**
     * The recoverer picks the template of the first entry whose key is assignable from the class of the record
     * value, so the order matters: a record that failed to deserialize carries its original {@code byte[]}.
     */
    @Bean
    public DeadLetterPublishingRecoverer deadLetterPublishingRecoverer(
            KafkaTemplate<String, byte[]> deadLetterKafkaTemplate,
            KafkaTemplate<String, Greeting> greetingKafkaTemplate,
            KafkaTemplate<String, String> kafkaTemplate) {
        Map<Class<?>, KafkaOperations<?, ?>> templates = new LinkedHashMap<>();
        templates.put(byte[].class, deadLetterKafkaTemplate);
        templates.put(Greeting.class, greetingKafkaTemplate);
        templates.put(String.class, kafkaTemplate);
        return new DeadLetterPublishingRecoverer(templates);
    }

    /** {@code DeserializationException} is not retried by default, so a malformed record goes straight to the DLT. */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(DeadLetterPublishingRecoverer recoverer) {
        // FixedBackOff counts retries: 2 retries after the first delivery are 3 attempts in total.
        return new DefaultErrorHandler(recoverer, new FixedBackOff(RETRY_INTERVAL_MS, MAX_ATTEMPTS - 1L));
    }
}
