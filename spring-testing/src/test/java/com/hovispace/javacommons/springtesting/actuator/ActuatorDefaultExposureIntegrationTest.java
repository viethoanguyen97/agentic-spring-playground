package com.hovispace.javacommons.springtesting.actuator;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.micrometer.metrics.test.autoconfigure.AutoConfigureMetrics;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

/**
 * With no extra properties only health is exposed. {@code @AutoConfigureMetrics} brings the metrics registry
 * back, so a 404 for Prometheus comes from the exposure setting and not from a missing registry.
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
    public void test_that_prometheus_and_other_endpoints_are_not_exposed_by_default() throws Exception {
        for (String endpoint : new String[] {"prometheus", "metrics", "env", "beans"}) {
            _mockMvc.perform(get("/actuator/" + endpoint)).andExpect(status().isNotFound());
        }
    }
}
