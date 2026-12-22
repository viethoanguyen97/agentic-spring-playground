package com.hovispace.javacommons.springgraphql;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

class SpringGraphQLApplicationUnitTest {

    @Test
    void main_passesArgumentsToSpringApplication() {
        String[] args = {"--server.port=0", "--spring.main.web-application-type=none"};

        try (MockedStatic<SpringApplication> mocked = mockStatic(SpringApplication.class)) {
            SpringGraphQLApplication.main(args);

            mocked.verify(() -> SpringApplication.run(SpringGraphQLApplication.class, args));
        }
    }
}
