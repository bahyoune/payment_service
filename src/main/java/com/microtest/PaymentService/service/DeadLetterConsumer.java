package com.microtest.PaymentService.service;

import com.microtest.event.OrderEvent;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class DeadLetterConsumer {

    @KafkaListener(topics = "${app.kafka.dlt.order}", groupId = "dlt-group")
    public void consumeDLT(OrderEvent event) {
        System.err.println("⚠️ Received from DLT: " + event);
        // store in DB, send alert, trigger manual review...
    }

}
