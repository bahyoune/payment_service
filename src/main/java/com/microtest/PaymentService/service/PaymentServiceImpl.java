package com.microtest.PaymentService.service;

import com.microtest.PaymentService.bean.Payment;
import com.microtest.PaymentService.bean.ProcessedPayment;
import com.microtest.PaymentService.enums.PaymentStatus;
import com.microtest.PaymentService.handlingError.InvalidAmountException;
import com.microtest.PaymentService.repo.PaymentRepo;
import com.microtest.PaymentService.repo.ProcessedPaymentRepo;
import com.microtest.event.OrderCreateEvent;
import com.microtest.event.OrderEvent;
import com.microtest.event.PaymentStatusEvent;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Date;
import java.util.Optional;

@Service
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    @Value("${app.kafka.topic.paymentSuccess}")
    private String paymentSuccess;
    @Value("${app.kafka.topic.paymentFailed}")
    private String paymentFailed;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    @Autowired
    private PaymentRepo paymentRepo;
    @Autowired
    private ProcessedPaymentRepo processedPaymentRepo;

    public PaymentServiceImpl(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    //<editor-fold defaultState="collapsed" desc="Payment status Event">
    public PaymentStatusEvent getResponseStatus(Long orderId) {
        log.info("getResponseStatus");
        Optional<Payment> paymentOptional = paymentRepo.getPaymentByOrderId(orderId, PaymentStatus.SUCCESS);

        if (paymentOptional.isPresent()) {
            log.info("Success");
            return PaymentStatusEvent.builder()
                    .OrderId(orderId)
                    .reason("SUCCESS")
                    .build();
        }

        log.warn("Not Found or Failed");
        return PaymentStatusEvent.builder()
                .OrderId(orderId)
                .reason("FAILURE")
                .build();
    }
    //</editor-fold>

    // <editor-fold defaultState="collapsed" desc="Simple test of Kafka communication">
    public void consume(OrderEvent event) {
        if ("1".equals(event.getOrderId())) {
            throw new RuntimeException("Processing failed for event: " + event);
        }
        log.info("received event: {} ", event);
        System.out.println("📥 received event: " + event);
    }

    public void consumeDLT(OrderEvent event, String error) {
        log.warn("Payment failed for order {} - reason: {}", event.getOrderId(), error);
        System.err.println("⚠️ Received from DLT: " + event);
        // store in DB, send alert, trigger manual review...
    }
    //</editor-fold>

    //<editor-fold defaultState="collapsed" desc="Payment Process + idempotency + DLT -> Saga">
    //<editor-fold defaultState="collapsed" desc="Payment Process + idempotency ">
    @Transactional
    public void process(OrderCreateEvent event) {

        if (processedPaymentRepo.existsById(event.orderId())) {
            log.warn("Payment already handled {}", event.orderId());
            return;
        }

        if (event.amount() < 500) {
            throw new InvalidAmountException("Invalid amount");
        }

        createPayment(event, true);
        processedPaymentRepo.save(ProcessedPayment.builder()
                .orderId(event.orderId())
                .status("SUCCESS")
                .processedAt(Instant.now())
                .build()
        );

        log.info("Charging {} ", event.amount());

        kafkaTemplate.send(
                paymentSuccess,
                event.orderId().toString(),
                PaymentStatusEvent.builder()
                        .OrderId(event.orderId())
                        .reason("COMPLETED")
                        .build()
        );
    }
    //</editor-fold>

    //<editor-fold defaultState="collapsed" desc="Payment DLT + idempotency">
    @Transactional
    public void handleDlt(OrderCreateEvent event, String error) {

        if (processedPaymentRepo.existsById(event.orderId())) {
            log.warn("DLT already handled for order {}", event.orderId());
            return;
        }

        createPayment(event, false);
        processedPaymentRepo.save(ProcessedPayment.builder()
                .orderId(event.orderId())
                .status("FAILED")
                .errorMessage(error)
                .processedAt(Instant.now())
                .build());

        log.error("Payment FAILED permanently for order {} - reason: {}",
                event.orderId(), error);

        kafkaTemplate.send(
                paymentFailed,
                event.orderId().toString(),
                PaymentStatusEvent.builder()
                        .OrderId(event.orderId())
                        .reason(error)
                        .build()
        );
    }
    //</editor-fold>

    //<editor-fold defaultState="collapsed" desc="Payment Process in DB">
    private void createPayment(OrderCreateEvent event, boolean success) {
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
    //</editor-fold>
    //</editor-fold>

}
