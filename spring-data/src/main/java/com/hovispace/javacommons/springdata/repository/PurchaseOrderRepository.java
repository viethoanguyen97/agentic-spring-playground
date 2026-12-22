package com.hovispace.javacommons.springdata.repository;

import com.hovispace.javacommons.springdata.entity.PurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {

    Page<PurchaseOrder> findByCustomerId(Long customerId, Pageable pageable);
}
