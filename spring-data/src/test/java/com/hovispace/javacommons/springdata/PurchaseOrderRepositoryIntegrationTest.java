package com.hovispace.javacommons.springdata;

import static org.assertj.core.api.Assertions.assertThat;

import com.hovispace.javacommons.springdata.entity.Customer;
import com.hovispace.javacommons.springdata.entity.PurchaseOrder;
import com.hovispace.javacommons.springdata.repository.CustomerRepository;
import com.hovispace.javacommons.springdata.repository.PurchaseOrderRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest
class PurchaseOrderRepositoryIntegrationTest {

    @DynamicPropertySource
    static void datasource(DynamicPropertyRegistry registry) {
        PostgresTestContainer.registerDataSource(registry);
    }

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
    void findByCustomerIdReturnsRequestedPage() {
        Customer ada = customerRepository.save(new Customer("Ada", "ada@example.com"));
        Customer bob = customerRepository.save(new Customer("Bob", "bob@example.com"));
        for (int i = 1; i <= 5; i++) {
            purchaseOrderRepository.save(new PurchaseOrder(ada, "A-" + i, BigDecimal.TEN));
        }
        purchaseOrderRepository.save(new PurchaseOrder(bob, "B-1", BigDecimal.ONE));

        Page<PurchaseOrder> page =
                purchaseOrderRepository.findByCustomerId(ada.getId(), PageRequest.of(1, 2, Sort.by("orderNumber")));

        assertThat(page.getContent()).extracting(PurchaseOrder::getOrderNumber).containsExactly("A-3", "A-4");
        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.getTotalPages()).isEqualTo(3);
    }
}
