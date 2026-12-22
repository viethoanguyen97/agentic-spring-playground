package com.hovispace.javacommons.springdata.repository;

import com.hovispace.javacommons.springdata.entity.Customer;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    Optional<Customer> findByEmail(String email);

    /** One statement: customers and their orders are fetched together. Do not page this query. */
    @EntityGraph(attributePaths = "orders")
    @Query("select c from Customer c order by c.name")
    List<Customer> findAllWithOrders();
}
