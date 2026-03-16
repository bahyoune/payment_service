package com.microtest.PaymentService.support;

import com.microtest.PaymentService.entity.Payment;
import com.microtest.PaymentService.entity.ProcessedPayment;
import com.microtest.PaymentService.enums.PaymentStatus;
import com.microtest.event.OrderCreateEvent;
import com.microtest.event.OrderEvent;

import java.time.Instant;
import java.util.Date;

public class TestEventFactory {

    public static OrderCreateEvent orderCreateEvent_500() {
        return OrderCreateEvent.builder()
                .orderId(2L)
                .amount(501)
                .userId("1")
                .build();
    }

    public static OrderCreateEvent orderCreateEvent_invalidPayment() {
        return OrderCreateEvent.builder()
                .orderId(1L)
                .amount(401)
                .userId("1")
                .build();
    }

    public static Payment payment() {
        return  Payment.builder()
                .orderId(1L)
                .amount(501)
                .status(PaymentStatus.SUCCESS)
                .d0(new Date())
                .id(2L)
                .build();
    }

    public static Payment payment_create() {
        return  Payment.builder()
                .orderId(1L)
                .amount(501)
                .status(PaymentStatus.SUCCESS)
                .d0(new Date())
                .build();
    }

    public static ProcessedPayment processedPayment_failed() {
        return  ProcessedPayment.builder()
                .orderId(1L)
                .processedAt(Instant.now())
                .status(PaymentStatus.FAILED.toString())
                .errorMessage("Invalid Amount")
                .build();
    }

    public static OrderEvent orderEvent() {
        return OrderEvent.builder()
                .orderId(2L)
                .userId("1")
                .amount(500)
                .build();
    }

    public static OrderEvent orderEvent_dlt() {
        return OrderEvent.builder()
                .orderId(1L)
                .userId("1")
                .amount(500)
                .build();
    }

}
