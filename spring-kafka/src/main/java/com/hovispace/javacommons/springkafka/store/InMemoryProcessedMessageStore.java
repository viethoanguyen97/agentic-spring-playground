package com.hovispace.javacommons.springkafka.store;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Keeps the most recent message ids in memory; when the capacity is exceeded the oldest id is forgotten.
 *
 * <p>A real service needs a persistent store shared by all instances (a database or Redis): this one forgets
 * everything on restart and only knows what its own JVM handled.
 */
@Component
public class InMemoryProcessedMessageStore implements ProcessedMessageStore {

    private final int _capacity;
    private final Map<String, Boolean> _processedIds;

    public InMemoryProcessedMessageStore(@Value("${kafka.processed-ids.capacity:10000}") int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1, was " + capacity);
        }
        _capacity = capacity;
        _processedIds = new LinkedHashMap<>() {
            @Override
            protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                return size() > _capacity;
            }
        };
    }

    @Override
    public synchronized boolean isProcessed(String messageId) {
        return _processedIds.containsKey(messageId);
    }

    @Override
    public synchronized void markProcessed(String messageId) {
        _processedIds.put(messageId, Boolean.TRUE);
    }
}
