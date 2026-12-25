package com.hovispace.javacommons.springtesting.dto;

import com.hovispace.javacommons.springtesting.entity.Employee;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(requiredProperties = {"id", "name", "version"})
public record EmployeeResponse(Long id, String name, Long version) {

    public static EmployeeResponse from(Employee employee) {
        return new EmployeeResponse(employee.getId(), employee.getName(), employee.getVersion());
    }
}
