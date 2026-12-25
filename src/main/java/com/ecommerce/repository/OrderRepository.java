package com.ecommerce.repository;

import com.ecommerce.entity.Order;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @EntityGraph(attributePaths = {"orderItems", "payment", "address"})
    List<Order> findByUserIdOrderByCreatedAtDesc(Long userId);

    @EntityGraph(attributePaths = {"orderItems", "payment", "address"})
    Optional<Order> findByIdAndUserId(Long id, Long userId);

    boolean existsByAddressId(Long addressId);

    List<Order> findByAddressId(Long addressId);
}
