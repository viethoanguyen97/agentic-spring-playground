package com.hovispace.javacommons.springkafka.consumer;

import static org.springframework.kafka.support.KafkaHeaders.RECEIVED_PARTITION;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.PartitionOffset;
import org.springframework.kafka.annotation.TopicPartition;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

@Component
public class KafkaConsumer {

    private static final Logger LOGGER = LoggerFactory.getLogger(KafkaConsumer.class);

    /** A message a listener received, with the partition it came from. */
    public record ReceivedMessage(String payload, int partition) {}

    // Keep what the listeners received, so tests can check it.
    private final List<ReceivedMessage> _headerMessages = new CopyOnWriteArrayList<>();
    private final List<ReceivedMessage> _partitionedMessages = new CopyOnWriteArrayList<>();
    private final List<ReceivedMessage> _filteredMessages = new CopyOnWriteArrayList<>();

    // Multiple listeners can be implemented for a topic, each with a different group Id. Furthermore, one consumer can
    // listen for messages from various topics:
    // @KafkaListener(topics = "topic1, topic2", groupId = "foo")
    @KafkaListener(topics = "grapes", groupId = "foo")
    public void listen(String message) {
        LOGGER.info("Received message in group foo: {} ", message);
    }

    // Spring also supports retrieval of one or more message headers using the @Header annotation in the listener:
    @KafkaListener(topics = "headers")
    public void listenWithHeader(@Payload String message, @Header(RECEIVED_PARTITION) int partition) {
        LOGGER.info("Received message: {}, from partition: {} ", message, partition);
        _headerMessages.add(new ReceivedMessage(message, partition));
    }

    // Consuming messages from a specific partition
    // Since the initialOffset has been sent to 0 in this listener, all the previously consumed messages from partitions
    // 0 and three will be re-consumed every time this listener is initialized.
    // If setting the offset is not required, we can use the partitions property of @TopicPartition annotation to set
    // only the partitions without the offset:
    // @KafkaListener(topicPartitions = @TopicPartition(topic = "topicName", partitions = { "0", "1" }))
    @KafkaListener(
            topicPartitions =
                    @TopicPartition(
                            topic = "partitioned",
                            partitionOffsets = {
                                @PartitionOffset(partition = "0", initialOffset = "0"),
                                @PartitionOffset(partition = "3", initialOffset = "0")
                            }),
            containerFactory = "partitionsKafkaListenerContainerFactory")
    public void listenToPartition(@Payload String message, @Header(RECEIVED_PARTITION) int partition) {
        LOGGER.info("Received message: {}, from partition: {} ", message, partition);
        _partitionedMessages.add(new ReceivedMessage(message, partition));
    }

    // Listener with message filter, all the messages matching the filter will be discarded.
    @KafkaListener(topics = "filtered", containerFactory = "filterKafkaListenerContainerFactory")
    public void listenWithMessageFilter(String message, @Header(RECEIVED_PARTITION) int partition) {
        LOGGER.info("Received message {} ", message);
        _filteredMessages.add(new ReceivedMessage(message, partition));
    }

    public List<ReceivedMessage> getHeaderMessages() {
        return List.copyOf(_headerMessages);
    }

    public List<ReceivedMessage> getPartitionedMessages() {
        return List.copyOf(_partitionedMessages);
    }

    public List<ReceivedMessage> getFilteredMessages() {
        return List.copyOf(_filteredMessages);
    }
}
