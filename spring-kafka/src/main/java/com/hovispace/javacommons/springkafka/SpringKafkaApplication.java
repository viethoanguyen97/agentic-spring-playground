package com.hovispace.javacommons.springkafka;

import com.hovispace.javacommons.springkafka.entity.Greeting;
import com.hovispace.javacommons.springkafka.producer.GreetingKafkaProducer;
import com.hovispace.javacommons.springkafka.producer.KafkaProducer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

@SpringBootApplication
public class SpringKafkaApplication {

    private static final Logger LOGGER = LoggerFactory.getLogger(SpringKafkaApplication.class);

    public static void main(String[] args) {
        int status = sendDemoMessages(SpringApplication.run(SpringKafkaApplication.class, args));
        if (status != 0) {
            System.exit(status);
        }
    }

    /** Sends the demo messages and closes the context. Returns 0 when every send completed, 1 otherwise. */
    static int sendDemoMessages(ConfigurableApplicationContext applicationContext) {
        try {
            KafkaProducer kafkaProducer = applicationContext.getBean(KafkaProducer.class);
            GreetingKafkaProducer greetingKafkaProducer = applicationContext.getBean(GreetingKafkaProducer.class);

            List<CompletableFuture<?>> sends = new ArrayList<>();

            // sending Hello World message to topic 'grapes'
            sends.add(kafkaProducer.sendMessage("grapes", "Hello, World!"));

            // sending message to a topic with 5 partition, each message to a different partition
            // but as per listener configuration in KafkaConsumer, only messages from partition 0 & 3 will be consumed.
            for (int i = 0; i < 5; i++) {
                sends.add(kafkaProducer.sendMessageToPartition("partitioned", "Hello to partitioned topic!", i));
            }

            // sending message to filtered topic
            // message with char sequence 'World' will be discarded
            sends.add(kafkaProducer.sendMessage("filtered", "Hello Grapes"));
            sends.add(kafkaProducer.sendMessage("filtered", "Hello World"));

            // sending message to greeting topic
            sends.add(greetingKafkaProducer.sendMessage("greeting", new Greeting("Greetings", "World!")));

            // Wait for the sends before the context (and the producers) close, or they could be lost.
            CompletableFuture.allOf(sends.toArray(CompletableFuture[]::new)).get(30, TimeUnit.SECONDS);
            return 0;
        } catch (ExecutionException | TimeoutException e) {
            LOGGER.error("Not every message was sent", e);
            return 1;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.error("Interrupted while waiting for the messages to be sent", e);
            return 1;
        } finally {
            applicationContext.close();
        }
    }
}
