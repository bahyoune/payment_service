package com.microtest.PaymentService.repo;

import com.microtest.PaymentService.bean.ProcessedPayment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedPaymentRepo extends JpaRepository<ProcessedPayment, Long> {
}
