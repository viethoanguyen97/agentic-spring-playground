package com.hovispace.javacommons.springdata;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * One PostgreSQL server shared by every integration test of this module, started on first use.
 * Testcontainers removes it when the JVM exits. Needs a running Docker daemon.
 *
 * Usage in a test class:
 * <pre>
 * &#64;DynamicPropertySource
 * static void datasource(DynamicPropertyRegistry registry) {
 *     PostgresTestContainer.registerDataSource(registry);
 * }
 * </pre>
 */
public final class PostgresTestContainer {

    private static final PostgreSQLContainer CONTAINER = new PostgreSQLContainer("postgres:18.1-alpine");

    static {
        CONTAINER.start();
    }

    private PostgresTestContainer() {}

    public static void registerDataSource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", CONTAINER::getJdbcUrl);
        registry.add("spring.datasource.username", CONTAINER::getUsername);
        registry.add("spring.datasource.password", CONTAINER::getPassword);
    }

    /**
     * The same settings as command-line arguments. Arguments passed to {@code run(...)} outrank
     * {@code application.properties}; {@code SpringApplicationBuilder.properties(...)} would not.
     */
    public static String[] dataSourceArguments() {
        return new String[] {
            "--spring.datasource.url=" + CONTAINER.getJdbcUrl(),
            "--spring.datasource.username=" + CONTAINER.getUsername(),
            "--spring.datasource.password=" + CONTAINER.getPassword()
        };
    }
}
