package com.microtest.PaymentService.repository;

import com.microtest.PaymentService.entity.ProcessedPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProcessedPaymentRepository extends JpaRepository<ProcessedPayment, Long> {

    @Query(
            value = "select s.orderId from ProcessedPayment s where s.orderId = :orderId"
    )
    Optional<Long> findByOrderId(@Param("orderId") Long orderId);

}
