package com.microtest.PaymentService.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/payment")
public class PaymentController {

    @GetMapping("/{productId}/availability")
    public ResponseEntity<Boolean> testPayment(@PathVariable String productId) {
        boolean res = !"out-of-stock".equalsIgnoreCase(productId);
    return   ResponseEntity.ok(res);
    }



}
