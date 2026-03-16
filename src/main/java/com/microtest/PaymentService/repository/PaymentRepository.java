package com.microtest.PaymentService.repository;

import com.microtest.PaymentService.entity.Payment;
import com.microtest.PaymentService.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    @Query(
            value = "select od from Payment od where od.orderId = :orderId and od.status = :status"
    )
    Optional<Payment> getPaymentByOrderIdAndStatus(@Param("orderId") Long orderId, @Param("status") PaymentStatus status);
}
