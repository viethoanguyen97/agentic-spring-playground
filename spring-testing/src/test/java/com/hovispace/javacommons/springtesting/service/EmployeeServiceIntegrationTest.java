package com.hovispace.javacommons.springtesting.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.hovispace.javacommons.springtesting.dto.EmployeeResponse;
import com.hovispace.javacommons.springtesting.dto.UpdateEmployeeRequest;
import com.hovispace.javacommons.springtesting.entity.Employee;
import com.hovispace.javacommons.springtesting.repository.EmployeeRepository;
import com.hovispace.javacommons.springtesting.service.impl.EmployeeServiceImpl;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.PageRequest;

@DataJpaTest
public class EmployeeServiceIntegrationTest {

    @TestConfiguration
    static class EmployeeServiceIntegrationTestContextConfiguration {

        @Bean
        public EmployeeService employeeService(EmployeeRepository employeeRepository) {
            return new EmployeeServiceImpl(employeeRepository, new SimpleMeterRegistry());
        }
    }

    @Resource
    private EmployeeRepository _employeeRepository;

    @Resource
    private EmployeeService _employeeService;

    @Test
    public void test_that_getEmployeeByName_returns_employee_if_name_is_valid() {
        _employeeRepository.save(new Employee("grapes"));

        Employee found = _employeeService.getEmployeeByName("grapes");

        assertThat(found.getName()).isEqualTo("grapes");
    }

    @Test
    public void test_that_getEmployees_returns_saved_employees_as_dtos() {
        _employeeRepository.saveAndFlush(new Employee("grapes"));

        assertThat(_employeeService.getEmployees(PageRequest.of(0, 20)).getContent())
                .extracting(EmployeeResponse::name)
                .containsExactly("grapes");
    }

    @Test
    public void test_that_updateEmployee_returns_incremented_version() {
        Employee saved = _employeeRepository.saveAndFlush(new Employee("grapes"));
        assertThat(saved.getVersion()).isZero();

        EmployeeResponse updated =
                _employeeService.updateEmployee(saved.getId(), new UpdateEmployeeRequest("apples", 0L));

        assertThat(updated.name()).isEqualTo("apples");
        assertThat(updated.version()).isEqualTo(1L);
    }
}
