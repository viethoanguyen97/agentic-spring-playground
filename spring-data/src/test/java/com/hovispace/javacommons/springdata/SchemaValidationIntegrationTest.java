package com.hovispace.javacommons.springdata;

import static org.assertj.core.api.Assertions.assertThat;

import com.hovispace.javacommons.springdata.entity.Customer;
import com.hovispace.javacommons.springdata.repository.CustomerRepository;
import com.hovispace.javacommons.springdata.repository.PurchaseOrderRepository;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
class SchemaValidationIntegrationTest {

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        PostgresTestContainer.registerDataSource(registry);
    }

    @Autowired
    Flyway flyway;

    @Autowired
    Environment environment;

    @Autowired
    DataSource dataSource;

    @Autowired
    CustomerRepository customerRepository;

    @Autowired
    PurchaseOrderRepository purchaseOrderRepository;

    @BeforeEach
    void cleanUp() {
        purchaseOrderRepository.deleteAllInBatch();
        customerRepository.deleteAllInBatch();
    }

    @Test
    void contextStartsWithFlywaySchemaAndValidatedMapping() {
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("1");
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");

        Customer saved = customerRepository.save(new Customer("Ada", "ada@example.com"));

        assertThat(customerRepository.findById(saved.getId()))
                .get()
                .extracting(Customer::getEmail)
                .isEqualTo("ada@example.com");
    }

    @Test
    void runsOnPostgreSql() throws Exception {
        try (var connection = dataSource.getConnection()) {
            assertThat(connection.getMetaData().getDatabaseProductName()).isEqualTo("PostgreSQL");
        }
    }
}
