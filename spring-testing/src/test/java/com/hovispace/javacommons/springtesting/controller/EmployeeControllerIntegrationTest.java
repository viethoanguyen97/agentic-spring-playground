package com.hovispace.javacommons.springtesting.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hovispace.javacommons.springtesting.config.SecurityConfiguration;
import com.hovispace.javacommons.springtesting.dto.UpdateEmployeeRequest;
import com.hovispace.javacommons.springtesting.entity.Employee;
import com.hovispace.javacommons.springtesting.repository.EmployeeRepository;
import com.hovispace.javacommons.springtesting.service.EmployeeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.ApplicationContext;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Full-context test: real controller, service, repository and H2, no mocks.
 * Isolated with a cleanup in {@code @BeforeEach}, not {@code @Transactional}, so the request
 * runs outside the test transaction like a real one.
 */
@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser(roles = {SecurityConfiguration.EMPLOYEE_READER, SecurityConfiguration.EMPLOYEE_WRITER})
public class EmployeeControllerIntegrationTest {

    @Autowired
    private MockMvc _mockMvc;

    @Autowired
    private EmployeeRepository _employeeRepository;

    @Autowired
    private EmployeeService _employeeService;

    @Autowired
    private PlatformTransactionManager _transactionManager;

    @Autowired
    private ApplicationContext _applicationContext;

    @BeforeEach
    void clean_database() {
        _employeeRepository.deleteAllInBatch();
    }

    @Test
    public void test_that_getEmployees_returns_saved_employee_from_database_in_paged_model() throws Exception {
        Employee saved = _employeeRepository.saveAndFlush(new Employee("grapes"));

        _mockMvc.perform(get("/api/employees").accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id").value(saved.getId()))
                .andExpect(jsonPath("$.content[0].name").value("grapes"))
                .andExpect(jsonPath("$.content[0].version").value(0));
    }

    @Test
    public void test_that_getEmployees_returns_empty_content_when_no_employees_exist() throws Exception {
        _mockMvc.perform(get("/api/employees").accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.page.totalElements").value(0));
    }

    @Test
    public void test_that_getEmployees_returns_all_saved_employees() throws Exception {
        _employeeRepository.saveAndFlush(new Employee("grapes"));
        _employeeRepository.saveAndFlush(new Employee("apples"));

        _mockMvc.perform(get("/api/employees").accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.content[*].name", containsInAnyOrder("grapes", "apples")));
    }

    @Test
    public void test_that_getEmployees_returns_requested_page_and_metadata() throws Exception {
        _employeeRepository.saveAndFlush(new Employee("a"));
        _employeeRepository.saveAndFlush(new Employee("b"));
        _employeeRepository.saveAndFlush(new Employee("c"));

        _mockMvc.perform(get("/api/employees")
                        .param("size", "2")
                        .param("page", "1")
                        .accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.number").value(1));
    }

    @Test
    public void test_that_getEmployees_uses_default_page_size_20() throws Exception {
        _mockMvc.perform(get("/api/employees").accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(20));
    }

    @Test
    public void test_that_getEmployees_caps_page_size_at_100() throws Exception {
        _mockMvc.perform(get("/api/employees").param("size", "500").accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(100));
    }

    @Test
    public void test_that_getEmployees_sorts_by_requested_property_and_by_id_by_default() throws Exception {
        _employeeRepository.saveAndFlush(new Employee("b"));
        _employeeRepository.saveAndFlush(new Employee("c"));
        _employeeRepository.saveAndFlush(new Employee("a"));

        _mockMvc.perform(get("/api/employees").accept(APPLICATION_JSON))
                .andExpect(jsonPath("$.content[*].name", contains("b", "c", "a")));
        _mockMvc.perform(get("/api/employees").param("sort", "name,asc").accept(APPLICATION_JSON))
                .andExpect(jsonPath("$.content[*].name", contains("a", "b", "c")));
        _mockMvc.perform(get("/api/employees").param("sort", "name,desc").accept(APPLICATION_JSON))
                .andExpect(jsonPath("$.content[*].name", contains("c", "b", "a")));
    }

    @Test
    public void test_that_getEmployees_returns_400_for_unknown_sort_property() throws Exception {
        _mockMvc.perform(get("/api/employees")
                        .param("sort", "salary")
                        .accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    public void test_that_getEmployeeById_returns_saved_employee_from_database() throws Exception {
        Employee saved = _employeeRepository.saveAndFlush(new Employee("grapes"));

        _mockMvc.perform(get("/api/employees/{id}", saved.getId()).accept(APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.name").value("grapes"))
                .andExpect(jsonPath("$.version").value(0));
    }

    @Test
    public void test_that_getEmployeeById_returns_404_problem_when_id_does_not_exist() throws Exception {
        Employee saved = _employeeRepository.saveAndFlush(new Employee("grapes"));

        _mockMvc.perform(get("/api/employees/{id}", saved.getId() + 1)
                        .accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Employee not found"));
    }

    @Test
    public void test_that_createEmployee_persists_and_returns_201_with_location() throws Exception {
        _mockMvc.perform(post("/api/employees")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON)
                        .content("{\"name\":\"grapes\"}"))
                .andExpect(status().isCreated())
                .andExpect(result -> {
                    Employee row = _employeeRepository.findAll().get(0);
                    assertThat(result.getResponse().getHeader("Location")).endsWith("/api/employees/" + row.getId());
                })
                .andExpect(jsonPath("$.name").value("grapes"))
                .andExpect(jsonPath("$.version").value(0));

        assertThat(_employeeRepository.findAll()).extracting(Employee::getName).containsExactly("grapes");
    }

    @Test
    public void test_that_createEmployee_returns_400_problem_when_name_too_long() throws Exception {
        _mockMvc.perform(post("/api/employees")
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON)
                        .content("{\"name\":\"" + "x".repeat(101) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[0].field").value("name"));

        assertThat(_employeeRepository.count()).isZero();
    }

    @Test
    public void test_that_updateEmployee_changes_name_and_increments_version() throws Exception {
        Employee saved = _employeeRepository.saveAndFlush(new Employee("grapes"));

        _mockMvc.perform(put("/api/employees/{id}", saved.getId())
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON)
                        .content("{\"name\":\"apples\",\"version\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("apples"))
                .andExpect(jsonPath("$.version").value(1));

        assertThat(_employeeRepository.findById(saved.getId()).orElseThrow().getName())
                .isEqualTo("apples");
    }

    @Test
    public void test_that_updateEmployee_returns_404_problem_when_id_unknown() throws Exception {
        _mockMvc.perform(put("/api/employees/{id}", 12345)
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON)
                        .content("{\"name\":\"apples\",\"version\":0}"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
    }

    @Test
    public void test_that_updateEmployee_returns_409_when_version_is_stale() throws Exception {
        Employee saved = _employeeRepository.saveAndFlush(new Employee("grapes"));

        _mockMvc.perform(put("/api/employees/{id}", saved.getId())
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON)
                        .content("{\"name\":\"first\",\"version\":0}"))
                .andExpect(status().isOk());

        _mockMvc.perform(put("/api/employees/{id}", saved.getId())
                        .contentType(APPLICATION_JSON)
                        .accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON)
                        .content("{\"name\":\"second\",\"version\":0}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409));

        assertThat(_employeeRepository.findById(saved.getId()).orElseThrow().getName())
                .isEqualTo("first");
    }

    /** Both transactions read version 0; the one that commits last must not overwrite the other. */
    @Test
    public void test_that_a_real_race_is_detected_by_the_version_column() {
        Long id = _employeeRepository.saveAndFlush(new Employee("grapes")).getId();
        TransactionTemplate outer = new TransactionTemplate(_transactionManager);
        TransactionTemplate concurrent = new TransactionTemplate(_transactionManager);
        concurrent.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        assertThatThrownBy(() -> outer.executeWithoutResult(tx -> {
                    _employeeRepository.findById(id).orElseThrow();
                    concurrent.executeWithoutResult(
                            other -> _employeeService.updateEmployee(id, new UpdateEmployeeRequest("first", 0L)));
                    _employeeService.updateEmployee(id, new UpdateEmployeeRequest("second", 0L));
                }))
                .isInstanceOf(OptimisticLockingFailureException.class);

        assertThat(_employeeRepository.findById(id).orElseThrow().getName()).isEqualTo("first");
    }

    @Test
    public void test_that_deleteEmployee_removes_row_and_returns_204() throws Exception {
        Employee saved = _employeeRepository.saveAndFlush(new Employee("grapes"));

        _mockMvc.perform(delete("/api/employees/{id}", saved.getId())).andExpect(status().isNoContent());

        assertThat(_employeeRepository.count()).isZero();
    }

    @Test
    public void test_that_deleteEmployee_returns_404_when_id_unknown() throws Exception {
        _mockMvc.perform(delete("/api/employees/{id}", 12345).accept(APPLICATION_JSON, APPLICATION_PROBLEM_JSON))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(APPLICATION_PROBLEM_JSON));
    }

    @Test
    public void test_that_open_in_view_is_disabled() {
        assertThat(_applicationContext.getBeanNamesForType(
                        org.springframework.orm.jpa.support.OpenEntityManagerInViewInterceptor.class))
                .isEmpty();
    }
}
