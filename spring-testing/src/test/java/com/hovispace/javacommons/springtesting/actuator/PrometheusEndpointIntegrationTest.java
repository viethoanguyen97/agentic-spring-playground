package com.hovispace.javacommons.springtesting.actuator;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hovispace.javacommons.springtesting.config.SecurityConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "management.endpoints.web.exposure.include=health,prometheus")
@AutoConfigureMockMvc
@AutoConfigureMetrics
@WithMockUser(
        roles = {
            SecurityConfiguration.EMPLOYEE_READER,
            SecurityConfiguration.EMPLOYEE_WRITER,
            SecurityConfiguration.MONITORING
        })
public class PrometheusEndpointIntegrationTest {

    @Autowired
    private MockMvc _mockMvc;

    @Test
    public void test_that_prometheus_exposes_http_and_employee_metrics_when_included() throws Exception {
        _mockMvc.perform(post("/api/employees").contentType(APPLICATION_JSON).content("{\"name\":\"prometheus\"}"))
                .andExpect(status().isCreated());
        _mockMvc.perform(get("/api/employees")).andExpect(status().isOk());

        _mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("http_server_requests_seconds_count")))
                .andExpect(content().string(containsString("employees_registered_total")));
    }
}
