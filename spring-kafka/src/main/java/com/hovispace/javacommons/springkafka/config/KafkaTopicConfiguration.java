package com.hovispace.javacommons.springkafka.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;

import static java.util.Collections.singletonMap;
import static org.apache.kafka.clients.admin.AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG;

/**
 * Previously we used to run command line tools to create topics in Kafka such as:
 * $ bin/kafka-topics.sh --create \
 *   --zookeeper localhost:2181 \
 *   --replication-factor 1 --partitions 1 \
 *   --topic mytopic
 * But with the introduction of AdminClient in Kafka, we can now create topics programmatically.
 *
 * We need to add the KafkaAdmin Spring bean, which will automatically add topics for all beans of type NewTopic:
 */

@Configuration
public class KafkaTopicConfiguration {

    /** Suffix the DeadLetterPublishingRecoverer adds to a topic name by default. */
    public static final String DLT_SUFFIX = "-dlt";

    @Value("${kafka.bootstrapAddress}")
    private String _bootstrapAddress;

    @Bean
    public KafkaAdmin kafkaAdmin() {
        return new KafkaAdmin(singletonMap(BOOTSTRAP_SERVERS_CONFIG, _bootstrapAddress));
    }

    @Bean
    public NewTopic topic1() {
        return new NewTopic("grapes", 1, (short) 1);
    }

    @Bean
    public NewTopic topic2() {
        return new NewTopic("partitioned", 6, (short) 1);
    }

    @Bean
    public NewTopic topic3() {
        return new NewTopic("filtered", 1, (short) 1);
    }

    @Bean
    public NewTopic topic4() {
        return new NewTopic("greeting", 1, (short) 1);
    }

    // The header listener subscribes to this topic; declare it instead of relying on broker auto-creation.
    @Bean
    public NewTopic headersTopic() {
        return TopicBuilder.name("headers").partitions(1).replicas(1).build();
    }

    // Dead-letter topics: the recoverer writes to the same partition number as the source record,
    // so each one needs at least as many partitions as its source topic.
    @Bean
    public NewTopic grapesDeadLetterTopic() {
        return deadLetterTopic("grapes", 1);
    }

    @Bean
    public NewTopic partitionedDeadLetterTopic() {
        return deadLetterTopic("partitioned", 6);
    }

    @Bean
    public NewTopic filteredDeadLetterTopic() {
        return deadLetterTopic("filtered", 1);
    }

    @Bean
    public NewTopic greetingDeadLetterTopic() {
        return deadLetterTopic("greeting", 1);
    }

    @Bean
    public NewTopic headersDeadLetterTopic() {
        return deadLetterTopic("headers", 1);
    }

    private static NewTopic deadLetterTopic(String sourceTopic, int partitions) {
        return TopicBuilder.name(sourceTopic + DLT_SUFFIX)
                .partitions(partitions)
                .replicas(1)
                .build();
    }
}
