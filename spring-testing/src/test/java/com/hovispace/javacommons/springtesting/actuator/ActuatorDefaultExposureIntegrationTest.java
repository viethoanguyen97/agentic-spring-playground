package com.hovispace.javacommons.springtesting.actuator;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hovispace.javacommons.springtesting.config.SecurityConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/**
 * With no extra properties only health is exposed. {@code @AutoConfigureMetrics} brings the metrics registry
 * back, so a missing Prometheus link comes from the exposure setting and not from a missing registry.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureMetrics
public class ActuatorDefaultExposureIntegrationTest {

    @Autowired
    private MockMvc _mockMvc;

    @Test
    public void test_that_health_is_exposed_by_default() throws Exception {
        _mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = SecurityConfiguration.MONITORING)
    public void test_that_prometheus_and_other_endpoints_are_not_exposed_by_default() throws Exception {
        // The status of a closed endpoint proves nothing: security answers first. The endpoint list shows what is on.
        _mockMvc.perform(get("/actuator"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.keys()", containsInAnyOrder("self", "health", "health-path")));

        for (String endpoint : new String[] {"prometheus", "metrics", "env", "beans"}) {
            _mockMvc.perform(get("/actuator/" + endpoint)).andExpect(status().isForbidden());
        }
    }
}
