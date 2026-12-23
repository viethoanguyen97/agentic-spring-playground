package com.hovispace.javacommons.springtesting.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hovispace.javacommons.springtesting.SpringTestingApplication;
import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringApplication;

public class MissingIssuerIntegrationTest {

    /** Reads only the main properties file, so the issuer that the test resources add is not there. */
    @Test
    public void test_that_the_application_does_not_start_without_an_issuer() {
        assertThatThrownBy(() -> SpringApplication.run(
                        SpringTestingApplication.class,
                        "--spring.config.location=classpath:/application.properties",
                        "--server.port=0"))
                .hasStackTraceContaining("Could not resolve placeholder 'JWT_ISSUER_URI'");
    }
}
