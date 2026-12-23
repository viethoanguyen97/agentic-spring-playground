package com.hovispace.javacommons.springtesting.security;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import com.hovispace.javacommons.springtesting.config.SecurityConfiguration;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.authority.AuthorityUtils;

/**
 * For tests that are not about security: every {@code MockMvc} request carries a mock JWT with all roles.
 * Not {@code @WithMockUser}: that is a user without a bearer token, and CSRF protection refuses its writes.
 */
@TestConfiguration(proxyBeanMethods = false)
public class MockTokenConfiguration {

    @Bean
    MockMvcBuilderCustomizer mockTokenOnEveryRequest() {
        return builder -> builder.defaultRequest(get("/").with(jwt().authorities(AuthorityUtils.createAuthorityList(
                "ROLE_" + SecurityConfiguration.EMPLOYEE_READER,
                "ROLE_" + SecurityConfiguration.EMPLOYEE_WRITER,
                "ROLE_" + SecurityConfiguration.MONITORING))));
    }
}
