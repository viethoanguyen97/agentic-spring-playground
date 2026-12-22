package com.hovispace.javacommons.springkafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.awaitility.Awaitility.await;

import com.hovispace.javacommons.springkafka.config.KafkaTopicConfiguration;
import com.hovispace.javacommons.springkafka.consumer.GreetingKafkaConsumer;
import com.hovispace.javacommons.springkafka.entity.Greeting;
import com.hovispace.javacommons.springkafka.producer.GreetingKafkaProducer;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.KafkaHeaders;

/**
 * Round trip through a real broker: GreetingKafkaProducer sends JSON, GreetingKafkaConsumer reads it back.
 * Needs a running Docker daemon.
 */
public class GreetingKafkaIntegrationTest extends AbstractKafkaIntegrationTest {

    private static final String GREETING_TOPIC = "greeting";

    @Autowired
    private GreetingKafkaProducer _greetingKafkaProducer;

    @Autowired
    private GreetingKafkaConsumer _greetingKafkaConsumer;

    @Autowired
    private KafkaTemplate<String, byte[]> _deadLetterKafkaTemplate;

    @Test
    public void test_that_sent_greeting_is_received_by_consumer() {
        _greetingKafkaProducer.sendMessage(GREETING_TOPIC, new Greeting("Hello", "Grapes"));

        await().atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> assertThat(_greetingKafkaConsumer.getReceivedGreetings())
                        .extracting(Greeting::getName, Greeting::getMessage)
                        .contains(tuple("Grapes", "Hello")));
    }

    @Test
    public void test_that_malformed_json_goes_to_dead_letter_topic_and_next_record_is_processed() throws Exception {
        byte[] malformed = ("{not-json " + UUID.randomUUID()).getBytes(StandardCharsets.UTF_8);
        String validName = "valid-" + UUID.randomUUID();

        _deadLetterKafkaTemplate.send(GREETING_TOPIC, malformed).get(10, TimeUnit.SECONDS);
        _greetingKafkaProducer
                .sendMessage(GREETING_TOPIC, new Greeting("after the malformed record", validName))
                .get(10, TimeUnit.SECONDS);

        await().atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> assertThat(_greetingKafkaConsumer.getReceivedGreetings())
                        .extracting(Greeting::getName)
                        .contains(validName));

        List<ConsumerRecord<String, byte[]>> deadLetters = DeadLetterTopicReader.awaitRecords(
                KAFKA.getBootstrapServers(),
                GREETING_TOPIC + KafkaTopicConfiguration.DLT_SUFFIX,
                record -> java.util.Arrays.equals(record.value(), malformed));

        Header originalTopic = deadLetters.get(0).headers().lastHeader(KafkaHeaders.DLT_ORIGINAL_TOPIC);
        assertThat(originalTopic).isNotNull();
        assertThat(new String(originalTopic.value(), StandardCharsets.UTF_8)).isEqualTo(GREETING_TOPIC);
    }

    @Test
    public void test_that_duplicate_message_id_is_processed_once() throws Exception {
        String name = "duplicate-" + UUID.randomUUID();
        String sentinelName = "sentinel-" + UUID.randomUUID();
        String messageId = UUID.randomUUID().toString();

        _greetingKafkaProducer
                .sendMessage(GREETING_TOPIC, new Greeting("first", name), messageId)
                .get(10, TimeUnit.SECONDS);
        _greetingKafkaProducer
                .sendMessage(GREETING_TOPIC, new Greeting("first", name), messageId)
                .get(10, TimeUnit.SECONDS);
        _greetingKafkaProducer
                .sendMessage(GREETING_TOPIC, new Greeting("sentinel", sentinelName))
                .get(10, TimeUnit.SECONDS);

        await().atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> assertThat(_greetingKafkaConsumer.getReceivedGreetings())
                        .extracting(Greeting::getName)
                        .contains(sentinelName));

        assertThat(_greetingKafkaConsumer.getReceivedGreetings())
                .extracting(Greeting::getName)
                .filteredOn(name::equals)
                .hasSize(1);
    }
}
