package com.hovispace.javacommons.springkafka.consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.hovispace.javacommons.springkafka.config.KafkaHeaderNames;
import com.hovispace.javacommons.springkafka.entity.Greeting;
import com.hovispace.javacommons.springkafka.store.ProcessedMessageStore;
import java.nio.charset.StandardCharsets;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class GreetingKafkaConsumerUnitTest {

    @Mock
    private ProcessedMessageStore _store;

    @Test
    public void test_that_new_message_is_processed_and_then_marked() {
        GreetingKafkaConsumer consumer = new GreetingKafkaConsumer(_store);
        Greeting greeting = new Greeting("Hello", "Grapes");
        when(_store.isProcessed("id-1")).thenReturn(false);

        consumer.greetingListener(record(greeting, "id-1"));

        InOrder inOrder = inOrder(_store);
        inOrder.verify(_store).isProcessed("id-1");
        inOrder.verify(_store).markProcessed("id-1");
        assertThat(consumer.getReceivedGreetings()).containsExactly(greeting);
    }

    @Test
    public void test_that_duplicate_message_is_skipped() {
        GreetingKafkaConsumer consumer = new GreetingKafkaConsumer(_store);
        when(_store.isProcessed("id-1")).thenReturn(true);

        consumer.greetingListener(record(new Greeting("Hello", "Grapes"), "id-1"));

        assertThat(consumer.getReceivedGreetings()).isEmpty();
        verify(_store, never()).markProcessed(anyString());
    }

    @Test
    public void test_that_message_without_id_is_processed_and_not_marked() {
        GreetingKafkaConsumer consumer = new GreetingKafkaConsumer(_store);
        Greeting greeting = new Greeting("Hello", "Grapes");

        consumer.greetingListener(record(greeting, null));

        assertThat(consumer.getReceivedGreetings()).containsExactly(greeting);
        verifyNoInteractions(_store);
    }

    private static ConsumerRecord<String, Greeting> record(Greeting greeting, String messageId) {
        ConsumerRecord<String, Greeting> record = new ConsumerRecord<>("greeting", 0, 0L, null, greeting);
        if (messageId != null) {
            record.headers().add(KafkaHeaderNames.MESSAGE_ID, messageId.getBytes(StandardCharsets.UTF_8));
        }
        return record;
    }
}
