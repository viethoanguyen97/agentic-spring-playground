package com.hovispace.javacommons.springdata;

import static org.assertj.core.api.Assertions.assertThat;

import com.hovispace.javacommons.springdata.entity.Customer;
import com.hovispace.javacommons.springdata.repository.CustomerRepository;
import com.hovispace.javacommons.springdata.repository.PurchaseOrderRepository;
import com.hovispace.javacommons.springdata.service.CustomerOrderService;
import java.time.Duration;
import java.time.Instant;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Timestamps are compared only between values read back from the database: PostgreSQL keeps microseconds,
 * an in-memory {@link Instant} can carry nanoseconds.
 */
@SpringBootTest
class AuditingIntegrationTest {

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        PostgresTestContainer.registerDataSource(registry);
    }

    @Autowired
    CustomerOrderService service;

    @Autowired
    CustomerRepository customerRepository;

    @Autowired
    PurchaseOrderRepository purchaseOrderRepository;

    @Autowired
    PlatformTransactionManager transactionManager;

    @BeforeEach
    void cleanUp() {
        purchaseOrderRepository.deleteAllInBatch();
        customerRepository.deleteAllInBatch();
    }

    @Test
    void setsCreatedAndUpdatedOnInsert() {
        Long id = service.registerCustomer("Ada", "ada@example.com").getId();

        Customer reloaded = customerRepository.findById(id).orElseThrow();

        assertThat(reloaded.getCreatedAt()).isNotNull();
        assertThat(reloaded.getUpdatedAt()).isNotNull();
    }

    @Test
    void updatesOnlyUpdatedAtOnChange() {
        Long id = service.registerCustomer("Ada", "ada@example.com").getId();
        Customer before = customerRepository.findById(id).orElseThrow();

        // make sure the next update falls into a later microsecond
        Awaitility.await()
                .atMost(Duration.ofSeconds(2))
                .until(() -> Instant.now().isAfter(before.getUpdatedAt().plusNanos(2_000)));

        new TransactionTemplate(transactionManager)
                .executeWithoutResult(
                        status -> customerRepository.findById(id).orElseThrow().rename("Ada Lovelace"));
        Customer after = customerRepository.findById(id).orElseThrow();

        assertThat(after.getName()).isEqualTo("Ada Lovelace");
        assertThat(after.getCreatedAt()).isEqualTo(before.getCreatedAt());
        assertThat(after.getUpdatedAt()).isAfter(before.getUpdatedAt());
    }
}
