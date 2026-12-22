package com.hovispace.javacommons.springkafka;

import com.hovispace.javacommons.springkafka.config.KafkaTopicConfiguration;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

/**
 * Test-only beans. The listener is declared here and not annotated with {@code @Component}, so the component
 * scan of the production application never picks it up.
 */
@TestConfiguration
public class KafkaTestConfiguration {

    public static final String ERROR_HANDLING_TOPIC = "error-handling-test";

    @Bean
    public NewTopic errorHandlingTestTopic() {
        return TopicBuilder.name(ERROR_HANDLING_TOPIC).partitions(1).replicas(1).build();
    }

    @Bean
    public NewTopic errorHandlingTestDeadLetterTopic() {
        return TopicBuilder.name(ERROR_HANDLING_TOPIC + KafkaTopicConfiguration.DLT_SUFFIX)
                .partitions(1)
                .replicas(1)
                .build();
    }

    @Bean
    public FailingTestListener failingTestListener() {
        return new FailingTestListener();
    }
}
