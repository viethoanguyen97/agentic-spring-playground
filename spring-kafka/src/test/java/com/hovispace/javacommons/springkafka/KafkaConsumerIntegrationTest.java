package com.hovispace.javacommons.springkafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.hovispace.javacommons.springkafka.consumer.KafkaConsumer;
import com.hovispace.javacommons.springkafka.consumer.KafkaConsumer.ReceivedMessage;
import com.hovispace.javacommons.springkafka.producer.KafkaProducer;
import java.time.Duration;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** The partitioned, filtered and header listeners of {@link KafkaConsumer}, against a real broker. */
public class KafkaConsumerIntegrationTest extends AbstractKafkaIntegrationTest {

    @Autowired
    private KafkaProducer _kafkaProducer;

    @Autowired
    private KafkaConsumer _kafkaConsumer;

    @Test
    public void test_that_partition_listener_receives_only_partitions_0_and_3() throws Exception {
        String payload = "partitioned-" + UUID.randomUUID();

        for (int partition = 0; partition < 6; partition++) {
            _kafkaProducer
                    .sendMessageToPartition("partitioned", payload, partition)
                    .get(10, TimeUnit.SECONDS);
        }

        await().atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> assertThat(partitionsOf(payload)).contains(0, 3));
        // Partitions 0 and 3 are the only ones the listener is assigned, so nothing else can arrive later.
        assertThat(partitionsOf(payload)).containsExactlyInAnyOrder(0, 3);
    }

    @Test
    public void test_that_filtered_listener_discards_messages_containing_world() throws Exception {
        String id = UUID.randomUUID().toString();

        // Both go to one partition, so the filtered "World" record is handled before the "Grapes" one.
        _kafkaProducer.sendMessage("filtered", "Hello World " + id).get(10, TimeUnit.SECONDS);
        _kafkaProducer.sendMessage("filtered", "Hello Grapes " + id).get(10, TimeUnit.SECONDS);

        await().atMost(Duration.ofSeconds(30))
                .untilAsserted(() -> assertThat(_kafkaConsumer.getFilteredMessages())
                        .extracting(ReceivedMessage::payload)
                        .contains("Hello Grapes " + id));
        assertThat(_kafkaConsumer.getFilteredMessages())
                .extracting(ReceivedMessage::payload)
                .doesNotContain("Hello World " + id);
    }

    @Test
    public void test_that_header_listener_receives_partition_header() throws Exception {
        String payload = "headers-" + UUID.randomUUID();

        _kafkaProducer.sendMessage("headers", payload).get(10, TimeUnit.SECONDS);

        await().atMost(Duration.ofSeconds(30))
                .untilAsserted(
                        () -> assertThat(_kafkaConsumer.getHeaderMessages()).contains(new ReceivedMessage(payload, 0)));
    }

    private Set<Integer> partitionsOf(String payload) {
        return _kafkaConsumer.getPartitionedMessages().stream()
                .filter(message -> message.payload().equals(payload))
                .map(ReceivedMessage::partition)
                .collect(Collectors.toSet());
    }
}
