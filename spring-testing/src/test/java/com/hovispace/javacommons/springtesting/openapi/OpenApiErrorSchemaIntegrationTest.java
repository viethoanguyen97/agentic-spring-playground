package com.hovispace.javacommons.springtesting.openapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hovispace.javacommons.springtesting.entity.Employee;
import com.hovispace.javacommons.springtesting.repository.EmployeeRepository;
import com.hovispace.javacommons.springtesting.security.MockTokenConfiguration;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** The schema {@code Problem} is written by hand, so nothing but this test keeps it in step with the real errors. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(MockTokenConfiguration.class)
class OpenApiErrorSchemaIntegrationTest {

    @Autowired
    private MockMvc _mockMvc;

    @Autowired
    private JsonMapper _jsonMapper;

    @Autowired
    private EmployeeRepository _employeeRepository;

    @BeforeEach
    void clean_database() {
        _employeeRepository.deleteAllInBatch();
    }

    @Test
    void test_that_an_invalid_body_matches_the_documented_problem() throws Exception {
        JsonNode problem =
                problemOf(post("/api/employees").contentType(APPLICATION_JSON).content("{}"), 400);

        JsonNode documentedError = problemSchema().at("/properties/errors/items/properties");
        assertThat(problem.at("/errors/0").propertyNames())
                .containsExactlyInAnyOrderElementsOf(documentedError.propertyNames());
    }

    @Test
    void test_that_other_errors_match_the_documented_problem() throws Exception {
        Long id = _employeeRepository.saveAndFlush(new Employee("grapes")).getId();

        problemOf(get("/api/employees").param("sort", "salary"), 400);
        problemOf(get("/api/employees/abc"), 400);
        problemOf(get("/api/employees/0"), 404);
        problemOf(
                put("/api/employees/" + id).contentType(APPLICATION_JSON).content("{\"name\":\"pears\",\"version\":7}"),
                409);
    }

    private JsonNode problemOf(MockHttpServletRequestBuilder request, int expectedStatus) throws Exception {
        JsonNode problem = json(request, expectedStatus);
        JsonNode schema = problemSchema();
        Collection<String> documented = schema.get("properties").propertyNames();
        List<String> required =
                schema.get("required").valueStream().map(JsonNode::asString).toList();
        assertThat(problem.propertyNames()).isSubsetOf(documented).containsAll(required);
        return problem;
    }

    private JsonNode problemSchema() throws Exception {
        return json(get("/v3/api-docs"), 200).at("/components/schemas/Problem");
    }

    private JsonNode json(MockHttpServletRequestBuilder request, int expectedStatus) throws Exception {
        return _jsonMapper.readTree(_mockMvc.perform(request)
                .andExpect(status().is(expectedStatus))
                .andReturn()
                .getResponse()
                .getContentAsByteArray());
    }
}
