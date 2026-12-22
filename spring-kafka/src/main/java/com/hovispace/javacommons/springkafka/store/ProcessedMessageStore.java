package com.hovispace.javacommons.springkafka.store;

/** Remembers which message ids a consumer has already handled, so a redelivered message has its effect once. */
public interface ProcessedMessageStore {

    boolean isProcessed(String messageId);

    void markProcessed(String messageId);
}
