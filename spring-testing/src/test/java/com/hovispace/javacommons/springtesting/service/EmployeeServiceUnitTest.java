package com.hovispace.javacommons.springtesting.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hovispace.javacommons.springtesting.dto.CreateEmployeeRequest;
import com.hovispace.javacommons.springtesting.dto.EmployeeResponse;
import com.hovispace.javacommons.springtesting.dto.UpdateEmployeeRequest;
import com.hovispace.javacommons.springtesting.entity.Employee;
import com.hovispace.javacommons.springtesting.repository.EmployeeRepository;
import com.hovispace.javacommons.springtesting.service.impl.EmployeeServiceImpl;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.annotation.Resource;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

@SpringJUnitConfig
public class EmployeeServiceUnitTest {

    @MockitoBean
    private EmployeeRepository _employeeRepository;

    @Resource
    private EmployeeService _employeeService;

    @Resource
    private MeterRegistry _meterRegistry;

    @Test
    public void test_that_getByName_returns_employee_if_name_is_vaid() {
        Employee employee = new Employee("grapes");
        Mockito.when(_employeeRepository.findByName("grapes")).thenReturn(employee);

        Employee found = _employeeService.getEmployeeByName("grapes");

        assertThat(found.getName()).isEqualTo("grapes");
    }

    @Test
    public void test_that_getEmployees_returns_mapped_page() {
        PageRequest pageable = PageRequest.of(0, 20, Sort.by("name"));
        Mockito.when(_employeeRepository.findAll(pageable))
                .thenReturn(new PageImpl<>(List.of(new Employee("grapes")), pageable, 1));

        assertThat(_employeeService.getEmployees(pageable).getContent())
                .containsExactly(new EmployeeResponse(null, "grapes", null));
    }

    @Test
    public void test_that_getEmployees_throws_for_unknown_sort_property() {
        PageRequest pageable = PageRequest.of(0, 20, Sort.by("salary"));

        assertThatThrownBy(() -> _employeeService.getEmployees(pageable))
                .isInstanceOf(InvalidSortPropertyException.class)
                .hasMessageContaining("salary");
        Mockito.verifyNoInteractions(_employeeRepository);
    }

    @Test
    public void test_that_getEmployeeById_returns_employee_if_id_exists() {
        Mockito.when(_employeeRepository.findById(1L)).thenReturn(Optional.of(new Employee("grapes")));

        assertThat(_employeeService.getEmployeeById(1L).name()).isEqualTo("grapes");
    }

    @Test
    public void test_that_getEmployeeById_throws_not_found() {
        Mockito.when(_employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> _employeeService.getEmployeeById(99L))
                .isInstanceOf(EmployeeNotFoundException.class)
                .hasMessage("Employee 99 not found");
    }

    @Test
    public void test_that_createEmployee_saves_and_maps() {
        Mockito.when(_employeeRepository.saveAndFlush(Mockito.any(Employee.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        EmployeeResponse created = _employeeService.createEmployee(new CreateEmployeeRequest("grapes"));

        assertThat(created.name()).isEqualTo("grapes");
        Mockito.verify(_employeeRepository).saveAndFlush(Mockito.any(Employee.class));
    }

    @Test
    public void test_that_createEmployee_increments_the_employees_created_counter() {
        double before = createdCount();
        Mockito.when(_employeeRepository.saveAndFlush(Mockito.any(Employee.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        _employeeService.createEmployee(new CreateEmployeeRequest("grapes"));
        assertThat(createdCount()).isEqualTo(before + 1);

        Mockito.when(_employeeRepository.saveAndFlush(Mockito.any(Employee.class)))
                .thenThrow(new IllegalStateException("db down"));
        assertThatThrownBy(() -> _employeeService.createEmployee(new CreateEmployeeRequest("apples")))
                .isInstanceOf(IllegalStateException.class);
        assertThat(createdCount()).isEqualTo(before + 1);
    }

    private double createdCount() {
        return _meterRegistry
                .get(EmployeeServiceImpl.EMPLOYEES_CREATED_METRIC)
                .counter()
                .count();
    }

    @Test
    public void test_that_updateEmployee_throws_conflict_when_version_differs() {
        // a new Employee has a null version, so a request carrying 5 does not match
        Mockito.when(_employeeRepository.findById(1L)).thenReturn(Optional.of(new Employee("grapes")));

        assertThatThrownBy(() -> _employeeService.updateEmployee(1L, new UpdateEmployeeRequest("apples", 5L)))
                .isInstanceOf(EmployeeVersionConflictException.class);
        Mockito.verify(_employeeRepository, Mockito.never()).saveAndFlush(Mockito.any());
    }

    @Test
    public void test_that_updateEmployee_throws_not_found_when_id_unknown() {
        Mockito.when(_employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> _employeeService.updateEmployee(99L, new UpdateEmployeeRequest("apples", 0L)))
                .isInstanceOf(EmployeeNotFoundException.class);
    }

    @Test
    public void test_that_deleteEmployee_throws_not_found_when_id_unknown() {
        Mockito.when(_employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> _employeeService.deleteEmployee(99L)).isInstanceOf(EmployeeNotFoundException.class);
        Mockito.verify(_employeeRepository, Mockito.never()).delete(Mockito.any());
    }

    @TestConfiguration
    static class EmployeeServiceUnitTestContextConfiguration {

        @Bean
        public MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }

        @Bean
        public EmployeeService employeeService(EmployeeRepository employeeRepository, MeterRegistry meterRegistry) {
            return new EmployeeServiceImpl(employeeRepository, meterRegistry);
        }
    }
}
