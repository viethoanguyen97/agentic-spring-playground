package com.hovispace.javacommons.springkafka.producer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hovispace.javacommons.springkafka.config.KafkaHeaderNames;
import com.hovispace.javacommons.springkafka.entity.Greeting;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

@ExtendWith(MockitoExtension.class)
public class GreetingKafkaProducerUnitTest {

    @Mock
    private KafkaTemplate<String, Greeting> _kafkaTemplate;

    @SuppressWarnings("unchecked")
    private final ArgumentCaptor<ProducerRecord<String, Greeting>> _recordCaptor =
            ArgumentCaptor.forClass(ProducerRecord.class);

    @Test
    public void test_that_message_id_is_sent_as_header() {
        when(_kafkaTemplate.send(_recordCaptor.capture())).thenReturn(new CompletableFuture<>());
        GreetingKafkaProducer producer = new GreetingKafkaProducer(_kafkaTemplate);

        producer.sendMessage("greeting", new Greeting("Hello", "Grapes"), "id-1");

        assertThat(messageId(_recordCaptor.getValue())).isEqualTo("id-1");
    }

    @Test
    public void test_that_single_argument_overload_generates_message_id() {
        when(_kafkaTemplate.send(_recordCaptor.capture())).thenReturn(new CompletableFuture<>());
        GreetingKafkaProducer producer = new GreetingKafkaProducer(_kafkaTemplate);

        producer.sendMessage("greeting", new Greeting("Hello", "Grapes"));

        assertThat(messageId(_recordCaptor.getValue())).isNotBlank();
        verify(_kafkaTemplate).send(_recordCaptor.getValue());
    }

    @Test
    public void test_that_failed_send_is_returned_exceptionally() {
        when(_kafkaTemplate.send(_recordCaptor.capture()))
                .thenReturn(CompletableFuture.<SendResult<String, Greeting>>failedFuture(
                        new IllegalStateException("broker down")));
        GreetingKafkaProducer producer = new GreetingKafkaProducer(_kafkaTemplate);

        CompletableFuture<SendResult<String, Greeting>> future =
                producer.sendMessage("greeting", new Greeting("Hello", "Grapes"));

        assertThat(future)
                .failsWithin(Duration.ofSeconds(1))
                .withThrowableThat()
                .withMessageContaining("broker down");
    }

    private static String messageId(ProducerRecord<String, Greeting> record) {
        return new String(
                record.headers().lastHeader(KafkaHeaderNames.MESSAGE_ID).value(), StandardCharsets.UTF_8);
    }
}
