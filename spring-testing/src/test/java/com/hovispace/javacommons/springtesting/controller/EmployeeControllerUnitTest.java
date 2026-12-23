package com.hovispace.javacommons.springtesting.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.hovispace.javacommons.springtesting.config.SecurityConfiguration;
import com.hovispace.javacommons.springtesting.dto.CreateEmployeeRequest;
import com.hovispace.javacommons.springtesting.dto.EmployeeResponse;
import com.hovispace.javacommons.springtesting.dto.UpdateEmployeeRequest;
import com.hovispace.javacommons.springtesting.entity.Employee;
import com.hovispace.javacommons.springtesting.service.EmployeeNotFoundException;
import com.hovispace.javacommons.springtesting.service.EmployeeService;
import com.hovispace.javacommons.springtesting.service.EmployeeVersionConflictException;
import com.hovispace.javacommons.springtesting.service.InvalidSortPropertyException;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Web slice test: controller and {@code RestExceptionHandler} only, the service is a mock. */
@WebMvcTest(EmployeeController.class)
@Import(SecurityConfiguration.class)
@WithMockUser(roles = {SecurityConfiguration.EMPLOYEE_READER, SecurityConfiguration.EMPLOYEE_WRITER})
public class EmployeeControllerUnitTest {

    @Autowired
    private MockMvc _mockMvc;

    @MockitoBean
    private EmployeeService _employeeService;

    @Test
    public void test_that_getEmployees_returns_paged_model() throws Exception {
        when(_employeeService.getEmployees(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(new EmployeeResponse(1L, "grapes", 0L))));

        _mockMvc.perform(get("/api/employees").accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name", is("grapes")))
                .andExpect(jsonPath("$.content[0].version", is(0)))
                .andExpect(jsonPath("$.page.totalElements", is(1)));
    }

    @Test
    public void test_that_getEmployees_caps_page_size_at_100() throws Exception {
        when(_employeeService.getEmployees(any(Pageable.class))).thenReturn(new PageImpl<>(List.of()));

        _mockMvc.perform(get("/api/employees").param("size", "500").accept(APPLICATION_JSON))
                .andExpect(status().isOk());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(_employeeService).getEmployees(captor.capture());
        assertThat(captor.getValue().getPageSize()).isEqualTo(100);
    }

    @Test
    public void test_that_getEmployees_returns_400_problem_for_unknown_sort() throws Exception {
        when(_employeeService.getEmployees(any(Pageable.class)))
                .thenThrow(new InvalidSortPropertyException("salary", Set.of("id", "name")));

        _mockMvc.perform(get("/api/employees")
                        .param("sort", "salary")
                        .accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.detail", containsString("salary")));
    }

    @Test
    public void test_that_getEmployeeById_returns_employee_in_json_when_id_exists() throws Exception {
        when(_employeeService.getEmployeeById(1L)).thenReturn(new EmployeeResponse(1L, "grapes", 3L));

        _mockMvc.perform(get("/api/employees/1").accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(1)))
                .andExpect(jsonPath("$.name", is("grapes")))
                .andExpect(jsonPath("$.version", is(3)));
    }

    @Test
    public void test_that_getEmployeeById_returns_404_problem_when_id_does_not_exist() throws Exception {
        when(_employeeService.getEmployeeById(99L)).thenThrow(new EmployeeNotFoundException(99L));

        _mockMvc.perform(get("/api/employees/99").accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.title", is("Employee not found")))
                .andExpect(jsonPath("$.detail", is("Employee 99 not found")));
    }

    @Test
    public void test_that_createEmployee_returns_201_with_location_and_body() throws Exception {
        when(_employeeService.createEmployee(new CreateEmployeeRequest("grapes")))
                .thenReturn(new EmployeeResponse(7L, "grapes", 0L));

        _mockMvc.perform(post("/api/employees")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON)
                        .content("{\"name\":\"grapes\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/employees/7")))
                .andExpect(jsonPath("$.id", is(7)))
                .andExpect(jsonPath("$.version", is(0)));
    }

    @Test
    public void test_that_createEmployee_returns_400_problem_with_field_errors_when_name_blank() throws Exception {
        _mockMvc.perform(post("/api/employees")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON)
                        .content("{\"name\":\"  \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status", is(400)))
                .andExpect(jsonPath("$.errors[0].field", is("name")))
                .andExpect(jsonPath("$.errors[0].message", not(emptyString())));

        verifyNoInteractions(_employeeService);
    }

    @Test
    public void test_that_updateEmployee_returns_200_with_updated_employee() throws Exception {
        when(_employeeService.updateEmployee(5L, new UpdateEmployeeRequest("apples", 0L)))
                .thenReturn(new EmployeeResponse(5L, "apples", 1L));

        _mockMvc.perform(put("/api/employees/5")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON)
                        .content("{\"name\":\"apples\",\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name", is("apples")))
                .andExpect(jsonPath("$.version", is(1)));
    }

    @Test
    public void test_that_updateEmployee_returns_400_problem_when_version_missing() throws Exception {
        _mockMvc.perform(put("/api/employees/5")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON)
                        .content("{\"name\":\"apples\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field", is("version")));

        verify(_employeeService, never()).updateEmployee(any(), any());
    }

    @Test
    public void test_that_updateEmployee_returns_409_problem_on_version_conflict() throws Exception {
        when(_employeeService.updateEmployee(5L, new UpdateEmployeeRequest("apples", 0L)))
                .thenThrow(new EmployeeVersionConflictException(5L, 0L, 1L));

        _mockMvc.perform(put("/api/employees/5")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON)
                        .content("{\"name\":\"apples\",\"version\":0}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.title", is("Concurrent update")));
    }

    @Test
    public void test_that_updateEmployee_returns_409_problem_on_optimistic_locking_failure() throws Exception {
        when(_employeeService.updateEmployee(5L, new UpdateEmployeeRequest("apples", 0L)))
                .thenThrow(new ObjectOptimisticLockingFailureException(Employee.class, 5L));

        _mockMvc.perform(put("/api/employees/5")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON)
                        .content("{\"name\":\"apples\",\"version\":0}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status", is(409)))
                .andExpect(jsonPath("$.detail", not(containsString("springtesting"))));
    }

    @Test
    public void test_that_deleteEmployee_returns_204() throws Exception {
        _mockMvc.perform(delete("/api/employees/5")).andExpect(status().isNoContent());

        verify(_employeeService).deleteEmployee(5L);
    }

    @Test
    public void test_that_deleteEmployee_returns_404_problem_when_id_unknown() throws Exception {
        doThrow(new EmployeeNotFoundException(5L)).when(_employeeService).deleteEmployee(5L);

        _mockMvc.perform(delete("/api/employees/5").accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status", is(404)));
    }
}
