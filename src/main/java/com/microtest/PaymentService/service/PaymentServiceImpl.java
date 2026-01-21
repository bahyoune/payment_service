package com.microtest.PaymentService.service;

import com.microtest.PaymentService.bean.Payment;
import com.microtest.PaymentService.enums.PaymentStatus;
import com.microtest.PaymentService.repo.PaymentRepo;
import com.microtest.event.PaymentStatusEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class PaymentServiceImpl implements PaymentService {

    @Autowired
   private PaymentRepo paymentRepo;

    public PaymentStatusEvent getResponseStatus(Long orderId) {

        Optional<Payment>  paymentOptional = paymentRepo.getPaymentByOrderId(orderId, PaymentStatus.SUCCESS);

        if (paymentOptional.isPresent()) {
            return new PaymentStatusEvent(orderId, "SUCCESS");
        }
        return new PaymentStatusEvent(orderId, "FAILURE");
    }
}
