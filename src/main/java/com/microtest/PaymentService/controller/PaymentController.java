package com.microtest.PaymentService.controller;

import com.microtest.PaymentService.service.PaymentService;
import com.microtest.event.PaymentStatusEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/payment")
public class PaymentController {

    @Autowired
    private PaymentService paymentService;


    @GetMapping("/testInstance")
    public String testInstance() {
        return "Handled by payment-service instance: " + System.getenv("HOSTNAME");
    }

    //old_clean_code: testPayment
    //new_clean_code: OrderFeignService
    @GetMapping("/{productId}/availability")
    public ResponseEntity<Boolean> findOrderForProductExist(@PathVariable String productId) {
        boolean res = "check".equalsIgnoreCase(productId);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/{orderId}/status")
    public PaymentStatusEvent getPaymentStatus(@PathVariable Long orderId) {
        return paymentService.getPaymentStatus(orderId);
    }


}
