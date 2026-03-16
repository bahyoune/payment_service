package com.microtest.PaymentService.kafka;

import com.microtest.PaymentService.service.PaymentService;
import com.microtest.event.OrderCreateEvent;
import com.microtest.event.OrderEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;

@Component
public class PaymentConsumer {

    @Autowired
    private PaymentService paymentService;

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 1000),
            dltTopicSuffix = "-dlt"
    )
    @KafkaListener(
            topics = "${app.kafka.topic.ordercreate}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void consumeOrderInKafka(OrderEvent event) {
        paymentService.consumeOrderInKafka(event);
    }

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(delay = 1000),
            dltTopicSuffix = "-dlt"
    )
    @KafkaListener(
            topics = "${app.kafka.topic.order}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void sagaProcess(OrderCreateEvent event) {
        paymentService.sagaProcess(event);
    }


}
