package com.hovispace.javacommons.springdata.service.impl;

import com.hovispace.javacommons.springdata.dto.CustomerOrderSummary;
import com.hovispace.javacommons.springdata.entity.Customer;
import com.hovispace.javacommons.springdata.entity.PurchaseOrder;
import com.hovispace.javacommons.springdata.repository.CustomerRepository;
import com.hovispace.javacommons.springdata.repository.PurchaseOrderRepository;
import com.hovispace.javacommons.springdata.service.CustomerOrderService;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerOrderServiceImpl implements CustomerOrderService {

    private final CustomerRepository _customerRepository;
    private final PurchaseOrderRepository _purchaseOrderRepository;

    public CustomerOrderServiceImpl(
            CustomerRepository customerRepository, PurchaseOrderRepository purchaseOrderRepository) {
        _customerRepository = customerRepository;
        _purchaseOrderRepository = purchaseOrderRepository;
    }

    @Override
    @Transactional
    public Customer registerCustomer(String name, String email) {
        return _customerRepository.save(new Customer(name, email));
    }

    @Override
    @Transactional
    public PurchaseOrder placeOrder(Long customerId, String orderNumber, BigDecimal totalAmount) {
        Customer customer = _customerRepository
                .findById(customerId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown customer: " + customerId));
        return _purchaseOrderRepository.save(new PurchaseOrder(customer, orderNumber, totalAmount));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PurchaseOrder> findOrders(Long customerId, Pageable pageable) {
        return _purchaseOrderRepository.findByCustomerId(customerId, pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CustomerOrderSummary> summarizeCustomers() {
        return _customerRepository.findAllWithOrders().stream()
                .map(c -> new CustomerOrderSummary(
                        c.getName(),
                        c.getOrders().size(),
                        c.getOrders().stream()
                                .map(PurchaseOrder::getTotalAmount)
                                .reduce(BigDecimal.ZERO, BigDecimal::add)))
                .toList();
    }
}
