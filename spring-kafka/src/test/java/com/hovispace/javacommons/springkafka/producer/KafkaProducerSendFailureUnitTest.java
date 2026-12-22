package com.hovispace.javacommons.springkafka.producer;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;

/** A send to an address where no broker runs must fail the returned future. Needs no Docker. */
public class KafkaProducerSendFailureUnitTest {

    @Test
    public void test_that_failed_send_completes_future_exceptionally() {
        DefaultKafkaProducerFactory<String, String> producerFactory = new DefaultKafkaProducerFactory<>(Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                "127.0.0.1:1",
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class,
                ProducerConfig.MAX_BLOCK_MS_CONFIG,
                1000,
                ProducerConfig.REQUEST_TIMEOUT_MS_CONFIG,
                1000,
                ProducerConfig.DELIVERY_TIMEOUT_MS_CONFIG,
                2000));
        try {
            KafkaProducer producer = new KafkaProducer(new KafkaTemplate<>(producerFactory));

            CompletableFuture<?> future = producer.sendMessage("no-broker", "lost");

            assertThat(future).failsWithin(Duration.ofSeconds(15));
        } finally {
            producerFactory.destroy();
        }
    }
}
