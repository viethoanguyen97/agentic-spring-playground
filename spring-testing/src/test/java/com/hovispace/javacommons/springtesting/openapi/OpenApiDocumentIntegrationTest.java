package com.hovispace.javacommons.springtesting.openapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class OpenApiDocumentIntegrationTest {

    private static final Path COMMITTED = Path.of("openapi.yaml");
    private static final Path ACTUAL = Path.of("target", "openapi.yaml");

    @Autowired
    private MockMvc _mockMvc;

    @Test
    void test_that_the_committed_document_matches_the_code() throws Exception {
        String actual = _mockMvc.perform(get("/v3/api-docs.yaml"))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        Files.writeString(ACTUAL, actual);

        assertThat(actual)
                .as("The API changed. If that is intended and does not break clients: "
                        + "cp spring-testing/target/openapi.yaml spring-testing/openapi.yaml")
                .isEqualToNormalizingNewlines(Files.readString(COMMITTED));
    }
}
