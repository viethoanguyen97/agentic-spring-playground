package com.hovispace.javacommons.springkafka.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hovispace.javacommons.springkafka.entity.Greeting;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.common.record.TimestampType;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.support.SendResult;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.kafka.support.serializer.ErrorHandlingDeserializer;
import org.springframework.kafka.support.serializer.JsonDeserializer;

/** Checks the wiring of the recoverer without a broker, including that the DLT name matches {@code DLT_SUFFIX}. */
public class KafkaErrorHandlingConfigurationUnitTest {

    @SuppressWarnings("unchecked")
    @Test
    public void test_that_record_goes_to_topic_with_dlt_suffix_using_the_template_of_its_value_type() {
        KafkaTemplate<String, byte[]> byteTemplate = mock(KafkaTemplate.class);
        KafkaTemplate<String, Greeting> greetingTemplate = mock(KafkaTemplate.class);
        KafkaTemplate<String, String> stringTemplate = mock(KafkaTemplate.class);
        when(stringTemplate.send(org.mockito.ArgumentMatchers.<ProducerRecord<String, String>>any()))
                .thenReturn(CompletableFuture.<SendResult<String, String>>completedFuture(null));
        DeadLetterPublishingRecoverer recoverer = new KafkaErrorHandlingConfiguration()
                .deadLetterPublishingRecoverer(byteTemplate, greetingTemplate, stringTemplate);

        recoverer.accept(
                new ConsumerRecord<>("error-handling-test", 0, 0L, "key", "value"), new IllegalStateException("boom"));

        ArgumentCaptor<ProducerRecord<String, String>> captor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(stringTemplate).send(captor.capture());
        assertThat(captor.getValue().topic()).isEqualTo("error-handling-test" + KafkaTopicConfiguration.DLT_SUFFIX);
        assertThat(captor.getValue().partition()).isZero();
    }

    @SuppressWarnings("unchecked")
    @Test
    public void test_that_deserialization_failure_is_published_with_original_bytes() {
        KafkaTemplate<String, byte[]> byteTemplate = mock(KafkaTemplate.class);
        KafkaTemplate<String, Greeting> greetingTemplate = mock(KafkaTemplate.class);
        KafkaTemplate<String, String> stringTemplate = mock(KafkaTemplate.class);
        when(byteTemplate.send(org.mockito.ArgumentMatchers.<ProducerRecord<String, byte[]>>any()))
                .thenReturn(CompletableFuture.<SendResult<String, byte[]>>completedFuture(null));
        DeadLetterPublishingRecoverer recoverer = new KafkaErrorHandlingConfiguration()
                .deadLetterPublishingRecoverer(byteTemplate, greetingTemplate, stringTemplate);
        byte[] original = "{not-json".getBytes(StandardCharsets.UTF_8);
        // The real deserializer hands the failure over in a header and leaves the value null.
        RecordHeaders headers = new RecordHeaders();
        ErrorHandlingDeserializer<Greeting> deserializer =
                new ErrorHandlingDeserializer<>(new JsonDeserializer<>(Greeting.class, false));
        Greeting value = deserializer.deserialize("greeting", headers, original);
        assertThat(value).isNull();
        ConsumerRecord<String, Greeting> record = new ConsumerRecord<>(
                "greeting",
                0,
                0L,
                0L,
                TimestampType.CREATE_TIME,
                0,
                original.length,
                null,
                null,
                headers,
                Optional.empty());

        recoverer.accept(record, new DeserializationException("bad json", original, false, new RuntimeException()));

        ArgumentCaptor<ProducerRecord<String, byte[]>> captor = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(byteTemplate).send(captor.capture());
        assertThat(captor.getValue().topic()).isEqualTo("greeting" + KafkaTopicConfiguration.DLT_SUFFIX);
        assertThat(captor.getValue().value()).isEqualTo(original);
    }
}
