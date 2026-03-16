package com.microtest.PaymentService.kafka;

import com.microtest.event.PaymentStatusEvent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class KafkaPublish {

    @Value("${app.kafka.topic.paymentSuccess}")
    private String paymentSuccess;
    @Value("${app.kafka.topic.paymentFailed}")
    private String paymentFailed;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public KafkaPublish(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishPaymentResult(String orderId, boolean status, PaymentStatusEvent event) {
        String topicPayment;
        if (status) {
            topicPayment = paymentSuccess;
        } else {
            topicPayment = paymentFailed;
        }

        kafkaTemplate.send(
                topicPayment,
                orderId,
                event
        );
    }

}
