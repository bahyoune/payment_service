package com.microtest.PaymentService.service.impl;

import com.microtest.PaymentService.entity.Payment;
import com.microtest.PaymentService.entity.ProcessedPayment;
import com.microtest.PaymentService.enums.PaymentStatus;
import com.microtest.PaymentService.exception.InvalidAmountException;
import com.microtest.PaymentService.repository.PaymentRepository;
import com.microtest.PaymentService.repository.ProcessedPaymentRepository;
import com.microtest.PaymentService.kafka.KafkaPublish;
import com.microtest.PaymentService.service.PaymentService;
import com.microtest.event.OrderCreateEvent;
import com.microtest.event.OrderEvent;
import com.microtest.event.PaymentStatusEvent;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Date;
import java.util.Optional;

@Service
@Slf4j
public class PaymentServiceImpl implements PaymentService {


    @Autowired
    private PaymentRepository paymentRepo;
    @Autowired
    private ProcessedPaymentRepository processedPaymentRepo;

    @Autowired
    private KafkaPublish kafkaPublish;


    //<editor-fold defaultState="collapsed" desc="Payment status Event">
    public PaymentStatusEvent getPaymentStatus(Long orderId) {
        Optional<Payment> paymentOptional = paymentRepo.getPaymentByOrderIdAndStatus(orderId, PaymentStatus.SUCCESS);

        if (paymentOptional.isPresent()) {
            log.info("PaymentService: OrderId: {} payment status process Succeeded", orderId);
            return PaymentStatusEvent.builder()
                    .OrderId(orderId)
                    .reason("SUCCESS")
                    .build();
        }

        log.warn("PaymentService: OrderId: {} payment status process Not Found or Failed", orderId);
        return PaymentStatusEvent.builder()
                .OrderId(orderId)
                .reason("FAILURE")
                .build();
    }
    //</editor-fold>

    // <editor-fold defaultState="collapsed" desc="Simple test of Kafka communication">
    public void consumeOrderInKafka(OrderEvent event) {
        if (event.orderId().equals(1L)) {
            throw new RuntimeException("Processing failed for event: " + event);
        }
        log.info("PaymentService: received event: {} ", event);
        System.out.println("📥 received event: " + event);
        // store in DB, send alert, trigger manual review...
    }

    public void consumeOrderInKafkaDLT(OrderEvent event, String error) {
        log.warn("PaymentService: Payment failed for order {} - reason: {}", event.orderId(), error);
        System.err.println("⚠️ Received from DLT: " + event);
        // store in DB, send alert, trigger manual review...
    }
    //</editor-fold>

    //<editor-fold defaultState="collapsed" desc="Payment Process + idempotency + DLT -> Saga">
    //<editor-fold defaultState="collapsed" desc="Payment Process + idempotency ">
    @Transactional
    public void sagaProcess(OrderCreateEvent event) {
        //Idempotency verification
        if (processedPaymentRepo.findByOrderId(event.orderId()).isPresent()) {
            log.warn("Payment already handled {}", event.orderId());
            return;
        }

        if (event.amount() < 500) {
            throw new InvalidAmountException("Invalid amount");
        }

        createPayment(event, true);
        createIdempotency(event.orderId(), true, null);

        log.info("OrderId= {} payment succeeded Charging {} ", event.orderId(), event.amount());

        kafkaPublish.publishPaymentResult(event.orderId().toString(), true, PaymentStatusEvent.builder()
                .OrderId(event.orderId())
                .reason("COMPLETED")
                .build());

    }
    //</editor-fold>

    //<editor-fold defaultState="collapsed" desc="Payment DLT + idempotency">
    //old_clean_code: handleDlt
    //new_clean_code: sagaProcess
    @Transactional
    public void sagaProcessDlt(OrderCreateEvent event, String error) {

        //Idempotency verification
        if (processedPaymentRepo.findByOrderId(event.orderId()).isPresent()) {
            log.warn("DLT already handled for order {}", event.orderId());
            return;
        }

        createPayment(event, false);
        createIdempotency(event.orderId(), false, error);

        log.warn("Payment FAILED permanently for order {} - reason: {}", event.orderId(), error);

        kafkaPublish.publishPaymentResult(event.orderId().toString(), false, PaymentStatusEvent.builder()
                .OrderId(event.orderId())
                .reason(error)
                .build());

    }
    //</editor-fold>

    //<editor-fold defaultState="collapsed" desc="Payment Process in DB">
    public void createPayment(OrderCreateEvent event, boolean success) {
        Payment payment = Payment.builder()
                .orderId(event.orderId())
                .amount(event.amount())
                .d0(new Date())
                .build();

        if (success) {
            payment.setStatus(PaymentStatus.SUCCESS);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
        }
        paymentRepo.save(payment);
    }

    public void createIdempotency(Long orderId, boolean status, String error) {

        ProcessedPayment idempotency = ProcessedPayment.builder()
                .orderId(orderId)
                .processedAt(Instant.now())
                .errorMessage(error)
                .build();

        if (status) {
            idempotency.setStatus("SUCCESS");
        } else {
            idempotency.setStatus("FAILED");
        }
        processedPaymentRepo.save(idempotency);
    }
    //</editor-fold>
    //</editor-fold>

}
