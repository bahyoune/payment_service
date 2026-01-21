package com.microtest.PaymentService.service;

import com.microtest.PaymentService.bean.Payment;
import com.microtest.PaymentService.enums.PaymentStatus;
import com.microtest.PaymentService.repo.PaymentRepo;
import com.microtest.event.OrderCreateEvent;
import com.microtest.event.OrderEvent;
import com.microtest.event.PaymentStatusEvent;
import com.microtest.event.PaymentSuccessEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
public class kafkaConsumer {

    @Autowired
    private PaymentRepo paymentRepo;

    @Value("${app.kafka.topic.paymentSuccess}")
    private String paymentSuccess;
    @Value("${app.kafka.topic.paymentFailed}")
    private String paymentFailed;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public kafkaConsumer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }


    //<editor-fold defaultState="collapsed" desc="Simple test of Kafka communication">


    //</editor-fold>

    // <editor-fold defaultState="collapsed" desc="Simple test of Kafka communication">
    @KafkaListener(topics = "${app.kafka.topic.order}", groupId = "${spring.kafka.consumer.group-id}", containerFactory = "kafkaListenerContainerFactory")
    public void consume(OrderEvent event) {
        if ("1".equals(event.getOrderId())) {
            throw new RuntimeException("Processing failed for event: " + event);
        }

        System.out.println("📥 received event: " + event);
    }
    //</editor-fold>


    //<editor-fold defaultState="collapsed" desc="For Saga Pattern ">
    @KafkaListener(topics = "${app.kafka.topic.ordercreate}", groupId = "${spring.kafka.consumer.group-id}", containerFactory = "kafkaListenerContainerFactory")
    public void processPayment(OrderCreateEvent event) {
        try {
            // simulate payment logic
            boolean success = event.amount() > 500;

            createPayment(event, success);

            if (!success) {
                throw new RuntimeException("Payment declined");
            }

            kafkaTemplate.send(paymentSuccess, event.orderId().toString(), new PaymentSuccessEvent(event.orderId()));

            System.out.println("Payment sent successfully");

        } catch (Exception ex) {

            kafkaTemplate.send(paymentFailed, event.orderId().toString(), new PaymentStatusEvent(event.orderId(), "Payment failed because the required amount is not in your account"));
            System.out.println("Payment failed because the required amount is not in your account");
        }
    }

    private void createPayment(OrderCreateEvent event, boolean success) {
        Payment payment = new Payment();
        payment.setOrderId(event.orderId());
        payment.setAmount(event.amount());
        payment.setD0(new Date());

        if (success) {
            payment.setStatus(PaymentStatus.SUCCESS);
        } else {
            payment.setStatus(PaymentStatus.FAILED);
        }

        paymentRepo.save(payment);
    }
    //</editor-fold>

}
