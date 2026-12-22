package com.hovispace.javacommons.springkafka.config;

/** Names of the record headers this module sets and reads. */
public final class KafkaHeaderNames {

    /** Identifies one logical message, so a consumer can ignore a second delivery of it. */
    public static final String MESSAGE_ID = "message-id";

    private KafkaHeaderNames() {}
}
