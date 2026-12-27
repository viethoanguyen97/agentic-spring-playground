package com.hovispace.javacommons.springtesting.actuator;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.hovispace.javacommons.springtesting.config.SecurityConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.info.GitProperties;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/** The build writes git.properties, so a running application can tell which commit it was built from. */
@SpringBootTest(properties = "management.endpoints.web.exposure.include=info")
@AutoConfigureMockMvc
class BuildInfoIntegrationTest {

    @Autowired
    private MockMvc _mockMvc;

    @Autowired
    private GitProperties _gitProperties;

    @Test
    @WithMockUser(roles = SecurityConfiguration.MONITORING)
    void test_that_info_shows_the_commit() throws Exception {
        assertThat(_gitProperties.getCommitId()).matches("[0-9a-f]{40}");
        assertThat(_gitProperties.get("build.version")).isNotBlank().doesNotContain("$");

        _mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.git.commit.id").value(_gitProperties.getShortCommitId()));
    }
}
