package com.hovispace.javacommons.springdata;

import static org.assertj.core.api.Assertions.assertThat;

import com.hovispace.javacommons.springdata.entity.Customer;
import com.hovispace.javacommons.springdata.entity.PurchaseOrder;
import com.hovispace.javacommons.springdata.repository.CustomerRepository;
import com.hovispace.javacommons.springdata.repository.PurchaseOrderRepository;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.util.List;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
class CustomerRepositoryIntegrationTest {

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        PostgresTestContainer.registerDataSource(registry);
    }

    @Autowired
    CustomerRepository customerRepository;

    @Autowired
    PurchaseOrderRepository purchaseOrderRepository;

    @Autowired
    EntityManagerFactory entityManagerFactory;

    @Autowired
    PlatformTransactionManager transactionManager;

    @BeforeEach
    void givenThreeCustomersWithTwoOrdersEach() {
        purchaseOrderRepository.deleteAllInBatch();
        customerRepository.deleteAllInBatch();
        for (int c = 1; c <= 3; c++) {
            Customer customer = customerRepository.save(new Customer("Customer " + c, "c" + c + "@example.com"));
            for (int o = 1; o <= 2; o++) {
                purchaseOrderRepository.save(new PurchaseOrder(customer, "C" + c + "-" + o, BigDecimal.TEN));
            }
        }
    }

    @Test
    void findAllWithOrdersUsesOneStatement() {
        Statistics statistics = statistics();
        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        statistics.clear();
        List<Integer> orderCounts = tx.execute(status -> {
            List<Customer> customers = customerRepository.findAllWithOrders();
            assertThat(customers).hasSize(3);
            return customers.stream().map(c -> c.getOrders().size()).toList();
        });

        assertThat(orderCounts).containsExactly(2, 2, 2);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void findAllThenLazyOrdersUsesOnePlusNStatements() {
        Statistics statistics = statistics();
        TransactionTemplate tx = new TransactionTemplate(transactionManager);

        statistics.clear();
        List<Integer> orderCounts = tx.execute(status -> customerRepository.findAll().stream()
                .map(c -> c.getOrders().size())
                .toList());

        assertThat(orderCounts).containsExactly(2, 2, 2);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(4);
    }

    private Statistics statistics() {
        return entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
    }
}
