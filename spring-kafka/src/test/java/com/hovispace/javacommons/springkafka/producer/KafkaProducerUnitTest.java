package com.hovispace.javacommons.springkafka.producer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
public class KafkaProducerUnitTest {

    @Mock
    private KafkaTemplate<String, String> _kafkaTemplate;

    @Test
    public void test_that_failed_send_returns_future_that_fails(CapturedOutput output) {
        when(_kafkaTemplate.send(anyString(), anyString()))
                .thenReturn(CompletableFuture.<SendResult<String, String>>failedFuture(
                        new IllegalStateException("broker down")));
        KafkaProducer producer = new KafkaProducer(_kafkaTemplate);

        CompletableFuture<SendResult<String, String>> future = producer.sendMessage("topic", "message");

        assertThat(future)
                .failsWithin(Duration.ofSeconds(1))
                .withThrowableThat()
                .withMessageContaining("broker down");
        assertThat(output).contains("Unable to send");
    }

    @Test
    public void test_that_exception_thrown_by_template_returns_future_that_fails() {
        when(_kafkaTemplate.send(anyString(), anyString())).thenThrow(new IllegalStateException("no metadata"));
        KafkaProducer producer = new KafkaProducer(_kafkaTemplate);

        assertThat(producer.sendMessage("topic", "message"))
                .failsWithin(Duration.ofSeconds(1))
                .withThrowableThat()
                .withMessageContaining("no metadata");
    }

    @Test
    public void test_that_failed_send_to_partition_returns_future_that_fails(CapturedOutput output) {
        when(_kafkaTemplate.send(anyString(), anyInt(), isNull(), any(String.class)))
                .thenReturn(CompletableFuture.<SendResult<String, String>>failedFuture(
                        new IllegalStateException("broker down")));
        KafkaProducer producer = new KafkaProducer(_kafkaTemplate);

        CompletableFuture<SendResult<String, String>> future = producer.sendMessageToPartition("topic", "message", 2);

        assertThat(future)
                .failsWithin(Duration.ofSeconds(1))
                .withThrowableThat()
                .withMessageContaining("broker down");
        assertThat(output).contains("Unable to send");
    }
}
