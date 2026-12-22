package com.hovispace.javacommons.springkafka.store;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

public class InMemoryProcessedMessageStoreUnitTest {

    @Test
    public void test_that_marked_id_is_processed() {
        InMemoryProcessedMessageStore store = new InMemoryProcessedMessageStore(10);

        assertThat(store.isProcessed("a")).isFalse();
        store.markProcessed("a");

        assertThat(store.isProcessed("a")).isTrue();
        assertThat(store.isProcessed("b")).isFalse();
    }

    @Test
    public void test_that_oldest_id_is_evicted_when_capacity_is_exceeded() {
        InMemoryProcessedMessageStore store = new InMemoryProcessedMessageStore(2);

        store.markProcessed("a");
        store.markProcessed("b");
        store.markProcessed("c");

        assertThat(store.isProcessed("a")).isFalse();
        assertThat(store.isProcessed("b")).isTrue();
        assertThat(store.isProcessed("c")).isTrue();
    }

    @Test
    public void test_that_capacity_below_one_is_rejected() {
        assertThatThrownBy(() -> new InMemoryProcessedMessageStore(0)).isInstanceOf(IllegalArgumentException.class);
    }
}
