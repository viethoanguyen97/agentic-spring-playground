package com.hovispace.javacommons.springdata.service;

import com.hovispace.javacommons.springdata.dto.CustomerOrderSummary;
import com.hovispace.javacommons.springdata.entity.Customer;
import com.hovispace.javacommons.springdata.entity.PurchaseOrder;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CustomerOrderService {

    Customer registerCustomer(String name, String email);

    PurchaseOrder placeOrder(Long customerId, String orderNumber, BigDecimal totalAmount);

    Page<PurchaseOrder> findOrders(Long customerId, Pageable pageable);

    List<CustomerOrderSummary> summarizeCustomers();
}
