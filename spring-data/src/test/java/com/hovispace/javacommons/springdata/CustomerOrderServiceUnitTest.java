package com.hovispace.javacommons.springdata;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.hovispace.javacommons.springdata.dto.CustomerOrderSummary;
import com.hovispace.javacommons.springdata.entity.Customer;
import com.hovispace.javacommons.springdata.entity.PurchaseOrder;
import com.hovispace.javacommons.springdata.repository.CustomerRepository;
import com.hovispace.javacommons.springdata.repository.PurchaseOrderRepository;
import com.hovispace.javacommons.springdata.service.impl.CustomerOrderServiceImpl;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CustomerOrderServiceUnitTest {

    @Mock
    CustomerRepository customerRepository;

    @Mock
    PurchaseOrderRepository purchaseOrderRepository;

    @InjectMocks
    CustomerOrderServiceImpl service;

    @Test
    void placeOrderForUnknownCustomerThrows() {
        when(customerRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.placeOrder(42L, "X-1", BigDecimal.TEN))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unknown customer: 42");
        verifyNoInteractions(purchaseOrderRepository);
    }

    @Test
    void placeOrderSavesOrderForKnownCustomer() {
        Customer ada = new Customer("Ada", "ada@example.com");
        when(customerRepository.findById(1L)).thenReturn(Optional.of(ada));
        when(purchaseOrderRepository.save(any(PurchaseOrder.class))).thenAnswer(i -> i.getArgument(0));

        PurchaseOrder order = service.placeOrder(1L, "X-1", BigDecimal.TEN);

        assertThat(order.getCustomer()).isSameAs(ada);
        verify(purchaseOrderRepository).save(order);
    }

    @Test
    void summarizeCustomersCountsOrdersAndSumsTotals() {
        Customer ada = new Customer("Ada", "ada@example.com");
        new PurchaseOrder(ada, "A-1", new BigDecimal("10.50"));
        new PurchaseOrder(ada, "A-2", new BigDecimal("4.50"));
        Customer bob = new Customer("Bob", "bob@example.com");
        when(customerRepository.findAllWithOrders()).thenReturn(List.of(ada, bob));

        List<CustomerOrderSummary> summaries = service.summarizeCustomers();

        assertThat(summaries)
                .containsExactly(
                        new CustomerOrderSummary("Ada", 2, new BigDecimal("15.00")),
                        new CustomerOrderSummary("Bob", 0, BigDecimal.ZERO));
    }
}
