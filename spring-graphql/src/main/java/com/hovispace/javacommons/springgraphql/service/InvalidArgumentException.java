package com.hovispace.javacommons.springgraphql.service;

/**
 * Thrown when a client sends an invalid argument. Mapped to a GraphQL {@code BAD_REQUEST} error.
 */
public class InvalidArgumentException extends RuntimeException {

    private final String _argumentName;

    public InvalidArgumentException(String argumentName, String reason) {
        super("Invalid argument '" + argumentName + "': " + reason);
        _argumentName = argumentName;
    }

    public InvalidArgumentException(String argumentName, String reason, Throwable cause) {
        super("Invalid argument '" + argumentName + "': " + reason, cause);
        _argumentName = argumentName;
    }

    public String getArgumentName() {
        return _argumentName;
    }
}
