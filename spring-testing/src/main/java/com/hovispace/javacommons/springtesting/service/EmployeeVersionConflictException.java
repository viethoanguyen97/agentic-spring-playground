package com.hovispace.javacommons.springtesting.service;

public class EmployeeVersionConflictException extends RuntimeException {

    public EmployeeVersionConflictException(Long id, Long expected, Long actual) {
        super("Employee " + id + " has version " + actual + ", request had " + expected);
    }
}
