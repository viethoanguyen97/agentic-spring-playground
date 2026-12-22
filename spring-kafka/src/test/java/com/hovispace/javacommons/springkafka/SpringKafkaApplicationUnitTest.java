package com.hovispace.javacommons.springkafka;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.hovispace.javacommons.springkafka.entity.Greeting;
import com.hovispace.javacommons.springkafka.producer.GreetingKafkaProducer;
import com.hovispace.javacommons.springkafka.producer.KafkaProducer;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ConfigurableApplicationContext;

@ExtendWith(MockitoExtension.class)
public class SpringKafkaApplicationUnitTest {

    @Mock
    private ConfigurableApplicationContext _context;

    @Mock
    private KafkaProducer _kafkaProducer;

    @Mock
    private GreetingKafkaProducer _greetingKafkaProducer;

    private void stubProducers(CompletableFuture<?> stringSend) {
        when(_context.getBean(KafkaProducer.class)).thenReturn(_kafkaProducer);
        when(_context.getBean(GreetingKafkaProducer.class)).thenReturn(_greetingKafkaProducer);
        lenient().doReturn(stringSend).when(_kafkaProducer).sendMessage(anyString(), anyString());
        lenient()
                .doReturn(CompletableFuture.completedFuture(null))
                .when(_kafkaProducer)
                .sendMessageToPartition(anyString(), anyString(), anyInt());
        lenient()
                .doReturn(CompletableFuture.completedFuture(null))
                .when(_greetingKafkaProducer)
                .sendMessage(anyString(), any(Greeting.class));
    }

    @Test
    public void test_that_sendDemoMessages_returns_non_zero_and_closes_the_context_when_a_send_fails() {
        stubProducers(CompletableFuture.failedFuture(new RuntimeException("no broker")));

        assertThat(SpringKafkaApplication.sendDemoMessages(_context)).isEqualTo(1);
        verify(_context).close();
    }

    @Test
    public void test_that_sendDemoMessages_returns_zero_when_all_sends_succeed() {
        stubProducers(CompletableFuture.completedFuture(null));

        assertThat(SpringKafkaApplication.sendDemoMessages(_context)).isZero();
        verify(_context).close();
    }

    @Test
    public void test_that_sendDemoMessages_returns_non_zero_and_keeps_the_interrupt_flag_when_interrupted() {
        stubProducers(new CompletableFuture<>());

        Thread.currentThread().interrupt();
        try {
            assertThat(SpringKafkaApplication.sendDemoMessages(_context)).isEqualTo(1);
        } finally {
            // Thread.interrupted() also clears the flag, so it cannot leak into the next test
            assertThat(Thread.interrupted()).isTrue();
        }
        verify(_context).close();
    }
}
