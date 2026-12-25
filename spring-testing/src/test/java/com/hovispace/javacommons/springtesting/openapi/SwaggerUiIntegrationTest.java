package com.hovispace.javacommons.springtesting.openapi;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** All requests are anonymous: a browser that opens Swagger UI has no token yet. */
@SpringBootTest
@AutoConfigureMockMvc
class SwaggerUiIntegrationTest {

    @Autowired
    private MockMvc _mockMvc;

    @Test
    void test_that_swagger_ui_is_off_by_default() throws Exception {
        for (String path : List.of(
                "/swagger-ui.html",
                "/swagger-ui/index.html",
                "/swagger-ui/swagger-ui-bundle.js",
                "/v3/api-docs/swagger-config")) {
            _mockMvc.perform(get(path)).andExpect(status().isNotFound());
        }
        // The files are in the jar and Spring Boot would serve them here
        _mockMvc.perform(get("/webjars/swagger-ui/index.html")).andExpect(status().isUnauthorized());
    }

    @Test
    void test_that_the_description_is_public_but_the_api_is_not() throws Exception {
        _mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
        _mockMvc.perform(post("/v3/api-docs")).andExpect(status().isUnauthorized());
        _mockMvc.perform(get("/api/employees")).andExpect(status().isUnauthorized());
    }

    @Nested
    @TestPropertySource(properties = "SWAGGER_UI_ENABLED=true")
    class SwitchedOn {

        @Test
        void test_that_swagger_ui_loads_with_the_api_description() throws Exception {
            _mockMvc.perform(get("/swagger-ui.html")).andExpect(redirectedUrl("/swagger-ui/index.html"));
            _mockMvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
            _mockMvc.perform(get("/swagger-ui/swagger-ui-bundle.js")).andExpect(status().isOk());
            _mockMvc.perform(get("/v3/api-docs/swagger-config"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.url").value("/v3/api-docs"));
        }
    }
}
