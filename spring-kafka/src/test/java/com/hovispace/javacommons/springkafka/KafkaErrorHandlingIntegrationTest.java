package com.hovispace.javacommons.springkafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.hovispace.javacommons.springkafka.config.KafkaErrorHandlingConfiguration;
import com.hovispace.javacommons.springkafka.config.KafkaTopicConfiguration;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.AbstractMessageListenerContainer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.KafkaHeaders;

/** Retries and the dead-letter topic, against a real broker. */
public class KafkaErrorHandlingIntegrationTest extends AbstractKafkaIntegrationTest {

    private static final String TOPIC = KafkaTestConfiguration.ERROR_HANDLING_TOPIC;
    private static final String DLT = TOPIC + KafkaTopicConfiguration.DLT_SUFFIX;

    @Autowired
    private KafkaTemplate<String, String> _kafkaTemplate;

    @Autowired
    private FailingTestListener _failingTestListener;

    @Autowired
    private KafkaListenerEndpointRegistry _registry;

    @Autowired
    private DefaultErrorHandler _kafkaErrorHandler;

    @Test
    public void test_that_transient_failure_is_retried_and_then_succeeds() throws Exception {
        String payload = "transient-" + UUID.randomUUID();

        _kafkaTemplate.send(TOPIC, payload).get(10, TimeUnit.SECONDS);

        await().atMost(Duration.ofSeconds(30))
                .untilAsserted(
                        () -> assertThat(_failingTestListener.succeeded()).contains(payload));
        assertThat(_failingTestListener.attempts(payload)).isEqualTo(KafkaErrorHandlingConfiguration.MAX_ATTEMPTS);

        boolean noDeadLetter = DeadLetterTopicReader.noRecordWithin(
                KAFKA.getBootstrapServers(), DLT, Duration.ofSeconds(2), record -> isPayload(record, payload));
        assertThat(noDeadLetter).isTrue();
    }

    @Test
    public void test_that_permanent_failure_goes_to_dead_letter_topic_after_max_attempts() throws Exception {
        String payload = "permanent-" + UUID.randomUUID();

        _kafkaTemplate.send(TOPIC, payload).get(10, TimeUnit.SECONDS);

        List<ConsumerRecord<String, byte[]>> deadLetters = DeadLetterTopicReader.awaitRecords(
                KAFKA.getBootstrapServers(), DLT, record -> isPayload(record, payload));

        assertThat(_failingTestListener.attempts(payload)).isEqualTo(KafkaErrorHandlingConfiguration.MAX_ATTEMPTS);

        ConsumerRecord<String, byte[]> deadLetter = deadLetters.get(0);
        assertThat(header(deadLetter, KafkaHeaders.DLT_ORIGINAL_TOPIC)).isEqualTo(TOPIC);
        assertThat(deadLetter.headers().lastHeader(KafkaHeaders.DLT_EXCEPTION_FQCN))
                .isNotNull();
        assertThat(header(deadLetter, KafkaHeaders.DLT_EXCEPTION_STACKTRACE))
                .contains("IllegalStateException")
                .contains("permanent failure " + payload);

        // No further attempt happens after the record went to the dead-letter topic.
        await().during(Duration.ofSeconds(1))
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> assertThat(_failingTestListener.attempts(payload))
                        .isEqualTo(KafkaErrorHandlingConfiguration.MAX_ATTEMPTS));
    }

    @Test
    public void test_that_every_listener_container_uses_the_error_handler() {
        assertThat(_registry.getListenerContainers()).isNotEmpty();
        _registry
                .getListenerContainers()
                .forEach(container -> assertThat(
                                ((AbstractMessageListenerContainer<?, ?>) container).getCommonErrorHandler())
                        .isSameAs(_kafkaErrorHandler));
    }

    private static boolean isPayload(ConsumerRecord<String, byte[]> record, String payload) {
        return Arrays.equals(record.value(), payload.getBytes(StandardCharsets.UTF_8));
    }

    private static String header(ConsumerRecord<String, byte[]> record, String name) {
        return new String(record.headers().lastHeader(name).value(), StandardCharsets.UTF_8);
    }
}
