package com.hovispace.javacommons.springdata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.fail;

import java.util.Arrays;
import java.util.stream.Stream;
import org.hibernate.tool.schema.spi.SchemaManagementException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Starts the application against a schema where the migration {@code V2} (test only) renamed a column the
 * entity still maps. Hibernate's validation must stop the startup. It runs in its own schema, so the other
 * tests never see the renamed column.
 */
class SchemaMismatchIntegrationTest {

    @Test
    void startupFailsWhenColumnDoesNotMatchEntity() {
        // Command-line arguments outrank application.properties. SpringApplicationBuilder.properties(...)
        // sets default properties (lowest priority): the context would then try localhost:5432.
        String[] args = Stream.concat(
                        Arrays.stream(PostgresTestContainer.dataSourceArguments()),
                        Stream.of(
                                "--spring.flyway.locations=classpath:db/migration,classpath:db/mismatch",
                                "--spring.flyway.schemas=schema_mismatch",
                                "--spring.flyway.default-schema=schema_mismatch",
                                "--spring.jpa.properties.hibernate.default_schema=schema_mismatch"))
                .toArray(String[]::new);

        ConfigurableApplicationContext context = null;
        Throwable failure = null;
        try {
            context = new SpringApplicationBuilder(SpringDataApplication.class)
                    .web(WebApplicationType.NONE)
                    .run(args);
        } catch (Exception e) {
            failure = e;
        } finally {
            if (context != null) {
                context.close();
            }
        }

        if (failure == null) {
            fail("Startup should have failed on the schema mismatch");
        }
        Throwable schemaError = failure;
        while (schemaError != null && !(schemaError instanceof SchemaManagementException)) {
            schemaError = schemaError.getCause();
        }
        assertThat(schemaError).isInstanceOf(SchemaManagementException.class);
        assertThat(schemaError.getMessage()).contains("email");
    }
}
