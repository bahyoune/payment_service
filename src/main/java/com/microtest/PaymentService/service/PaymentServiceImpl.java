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
    //old_clean_code: getResponseStatus
    //new_clean_code: getPaymentStatus
    public PaymentStatusEvent getPaymentStatus(Long orderId) {
        //old_clean_code: getResponseStatus
        //new_clean_code: payment status in process...
        log.info("PaymentService: payment status in process...");
        Optional<Payment> paymentOptional = paymentRepo.getPaymentByOrderIdAndStatus(orderId, PaymentStatus.SUCCESS);

        if (paymentOptional.isPresent()) {
            //old_clean_code: Success
            //new_clean_code: OrderId: {} payment status process Succeeded
            log.info("PaymentService: OrderId: {} payment status process Succeeded", orderId);
            return PaymentStatusEvent.builder()
                    .OrderId(orderId)
                    .reason("SUCCESS")
                    .build();
        }

        //old_clean_code: Not Found or Failed
        //new_clean_code: OrderId: {} payment status process Not Found or Failed
        log.warn("PaymentService: OrderId: {} payment status process Not Found or Failed", orderId);
        return PaymentStatusEvent.builder()
                .OrderId(orderId)
                .reason("FAILURE")
                .build();
    }
    //</editor-fold>

    // <editor-fold defaultState="collapsed" desc="Simple test of Kafka communication">
    //old_clean_code: consume
    //new_clean_code: consumeOrderInKafka
    public void consumeOrderInKafka(OrderEvent event) {
        if ("1".equals(event.getOrderId())) {
            throw new RuntimeException("Processing failed for event: " + event);
        }
        log.info("PaymentService: received event: {} ", event);
        System.out.println("📥 received event: " + event);
        // store in DB, send alert, trigger manual review...
    }

    //old_clean_code: consumeDLT
    //new_clean_code: consumeOrderInKafka
    public void consumeOrderInKafkaDLT(OrderEvent event, String error) {
        log.warn("PaymentService: Payment failed for order {} - reason: {}", event.getOrderId(), error);
        System.err.println("⚠️ Received from DLT: " + event);
        // store in DB, send alert, trigger manual review...
    }
    //</editor-fold>

    //<editor-fold defaultState="collapsed" desc="Payment Process + idempotency + DLT -> Saga">
    //<editor-fold defaultState="collapsed" desc="Payment Process + idempotency ">
    //the last function contain the idempotency logic + kafka event + payment logic
    //in clean code function is recommended to be not surcharged by 2 different type of execution
    //if a function have more than one type of execution split to a make the function clean
    //old_clean_code: process
    //new_clean_code: sagaProcess
    @Transactional
    public void sagaProcess(OrderCreateEvent event) {

        if (processedPaymentRepo.existsById(event.orderId())) {
            log.warn("PaymentService: Payment already handled {}", event.orderId());
            return;
        }

        if (event.amount() < 500) {
            throw new InvalidAmountException("Invalid amount");
        }

        createPayment(event, true);
        createIdempotency(event.orderId(), true, null);


        //old_clean_code: Charging {}
        //new_clean_code: PaymentService: OrderId= {} payment succeeded Charging {}
        log.info("PaymentService: OrderId= {} payment succeeded Charging {} ",event.orderId(), event.amount());

        publishPaymentResult(event.orderId().toString(), true, PaymentStatusEvent.builder()
                .OrderId(event.orderId())
                .reason("COMPLETED")
                .build() );
    }
    //</editor-fold>

    //<editor-fold defaultState="collapsed" desc="Payment DLT + idempotency">
    //old_clean_code: handleDlt
    //new_clean_code: sagaProcess
    @Transactional
    public void sagaProcessDlt(OrderCreateEvent event, String error) {

        if (processedPaymentRepo.existsById(event.orderId())) {
            log.warn("DLT already handled for order {}", event.orderId());
            return;
        }

        createPayment(event, false);
        createIdempotency(event.orderId(), false, error);

        log.warn("Payment FAILED permanently for order {} - reason: {}", event.orderId(), error);

        publishPaymentResult(event.orderId().toString(), false, PaymentStatusEvent.builder()
                .OrderId(event.orderId())
                .reason(error)
                .build() );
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

    private void createIdempotency(Long orderId, boolean status, String error) {

        if (status) {
            processedPaymentRepo.save(ProcessedPayment.builder()
                    .orderId(orderId)
                    .status("SUCCESS")
                    .processedAt(Instant.now())
                    .build()
            );
        }else {
            processedPaymentRepo.save(ProcessedPayment.builder()
                    .orderId(orderId)
                    .status("FAILED")
                    .errorMessage(error)
                    .processedAt(Instant.now())
                    .build());
        }

    }

    private void publishPaymentResult(String orderId, boolean status, PaymentStatusEvent event) {
        String topicPayment;
        if (status) {
            topicPayment = paymentSuccess;
        }else {
           topicPayment = paymentFailed;
        }

        kafkaTemplate.send(
                topicPayment,
                orderId,
                event
        );
    }
    //</editor-fold>
    //</editor-fold>

}
