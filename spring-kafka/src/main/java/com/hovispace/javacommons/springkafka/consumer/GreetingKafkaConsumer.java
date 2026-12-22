package com.hovispace.javacommons.springkafka.consumer;

import com.hovispace.javacommons.springkafka.config.KafkaHeaderNames;
import com.hovispace.javacommons.springkafka.entity.Greeting;
import com.hovispace.javacommons.springkafka.store.ProcessedMessageStore;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class GreetingKafkaConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(GreetingKafkaConsumer.class);

    private final ProcessedMessageStore _processedMessageStore;

    // Keeps every greeting received, so tests can check what arrived.
    private final List<Greeting> _receivedGreetings = new CopyOnWriteArrayList<>();

    public GreetingKafkaConsumer(ProcessedMessageStore processedMessageStore) {
        _processedMessageStore = processedMessageStore;
    }

    /**
     * A broker can deliver a message twice, so an id that was already handled is skipped. The id is marked only
     * after the work succeeded: if the work fails, the retry must not be skipped. A message without an id is
     * always processed.
     */
    @KafkaListener(topics = "greeting", containerFactory = "greetingKafkaListenerContainerFactory")
    public void greetingListener(ConsumerRecord<String, Greeting> record) {
        String messageId = messageId(record);
        if (messageId != null && _processedMessageStore.isProcessed(messageId)) {
            LOGGER.info("Skipping duplicate greeting {}", messageId);
            return;
        }

        Greeting greeting = record.value();
        LOGGER.info("Received message: {}, {}", greeting.getName(), greeting.getMessage());
        _receivedGreetings.add(greeting);

        if (messageId != null) {
            _processedMessageStore.markProcessed(messageId);
        }
    }

    public List<Greeting> getReceivedGreetings() {
        return List.copyOf(_receivedGreetings);
    }

    private static String messageId(ConsumerRecord<String, Greeting> record) {
        Header header = record.headers().lastHeader(KafkaHeaderNames.MESSAGE_ID);
        return header == null ? null : new String(header.value(), StandardCharsets.UTF_8);
    }
}
