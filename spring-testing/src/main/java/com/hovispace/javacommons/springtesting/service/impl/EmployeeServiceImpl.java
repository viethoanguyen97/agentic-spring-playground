package com.hovispace.javacommons.springtesting.service.impl;

import com.hovispace.javacommons.springtesting.dto.CreateEmployeeRequest;
import com.hovispace.javacommons.springtesting.dto.EmployeeResponse;
import com.hovispace.javacommons.springtesting.dto.UpdateEmployeeRequest;
import com.hovispace.javacommons.springtesting.entity.Employee;
import com.hovispace.javacommons.springtesting.repository.EmployeeRepository;
import com.hovispace.javacommons.springtesting.service.EmployeeNotFoundException;
import com.hovispace.javacommons.springtesting.service.EmployeeService;
import com.hovispace.javacommons.springtesting.service.EmployeeVersionConflictException;
import com.hovispace.javacommons.springtesting.service.InvalidSortPropertyException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Objects;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class EmployeeServiceImpl implements EmployeeService {

    static final Set<String> ALLOWED_SORT_PROPERTIES = Set.of("id", "name");

    // Counts created employees, but is not named employees.created: the Prometheus format reserves the suffix _created.
    public static final String EMPLOYEES_CREATED_METRIC = "employees.registered";

    private final EmployeeRepository _employeeRepository;
    private final Counter _employeesCreated;

    public EmployeeServiceImpl(EmployeeRepository employeeRepository, MeterRegistry meterRegistry) {
        _employeeRepository = employeeRepository;
        _employeesCreated = Counter.builder(EMPLOYEES_CREATED_METRIC)
                .description("Employees created through the API")
                .register(meterRegistry);
    }

    @Override
    @Transactional(readOnly = true)
    public Employee getEmployeeByName(String name) {
        return _employeeRepository.findByName(name);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EmployeeResponse> getEmployees(Pageable pageable) {
        pageable.getSort().forEach(order -> {
            if (!ALLOWED_SORT_PROPERTIES.contains(order.getProperty())) {
                throw new InvalidSortPropertyException(order.getProperty(), ALLOWED_SORT_PROPERTIES);
            }
        });
        return _employeeRepository.findAll(pageable).map(EmployeeResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeResponse getEmployeeById(Long id) {
        return _employeeRepository
                .findById(id)
                .map(EmployeeResponse::from)
                .orElseThrow(() -> new EmployeeNotFoundException(id));
    }

    @Override
    @Transactional
    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        Employee saved = _employeeRepository.saveAndFlush(new Employee(request.name()));
        _employeesCreated.increment();
        return EmployeeResponse.from(saved);
    }

    @Override
    @Transactional
    public EmployeeResponse updateEmployee(Long id, UpdateEmployeeRequest request) {
        Employee employee = _employeeRepository.findById(id).orElseThrow(() -> new EmployeeNotFoundException(id));
        if (!Objects.equals(employee.getVersion(), request.version())) {
            throw new EmployeeVersionConflictException(id, request.version(), employee.getVersion());
        }
        employee.setName(request.name());
        // Flush so a real race surfaces here and the response carries the incremented version.
        return EmployeeResponse.from(_employeeRepository.saveAndFlush(employee));
    }

    @Override
    @Transactional
    public void deleteEmployee(Long id) {
        Employee employee = _employeeRepository.findById(id).orElseThrow(() -> new EmployeeNotFoundException(id));
        _employeeRepository.delete(employee);
    }
}
