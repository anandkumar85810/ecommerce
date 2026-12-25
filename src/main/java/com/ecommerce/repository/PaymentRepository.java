package com.ecommerce.repository;

import com.ecommerce.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    Optional<Payment> findByOrderId(Long orderId);

    Optional<Payment> findByOrderIdAndOrderUserId(Long orderId, Long userId);

    @Query(
            value = """
                    select p.*
                    from payments p
                    join orders o on o.id = p.order_id
                    where p.order_id = :orderId
                      and o.user_id = :userId
                    for update
                    """,
            nativeQuery = true
    )
    Optional<Payment> findByOrderIdAndOrderUserIdForUpdate(
            @Param("orderId") Long orderId,
            @Param("userId") Long userId);

    List<Payment> findByOrderUserIdOrderByCreatedAtDesc(Long userId);
}
