package com.microtest.PaymentService.service;

import com.microtest.event.OrderEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class kafkaConsumer {

    @KafkaListener(topics = "${app.kafka.topic.order}", groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory")

    public void consume(OrderEvent event) {
        if ("1".equals(event.getOrderId())) {
            throw new RuntimeException("Processing failed for event: " + event);
        }

        System.out.println("📥 received event: " + event);
    }

}
