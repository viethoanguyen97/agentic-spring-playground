package com.hovispace.javacommons.springtesting.service;

import java.util.Set;

public class InvalidSortPropertyException extends RuntimeException {

    public InvalidSortPropertyException(String property, Set<String> allowed) {
        super("Cannot sort by '" + property + "'; allowed: " + allowed);
    }
}
