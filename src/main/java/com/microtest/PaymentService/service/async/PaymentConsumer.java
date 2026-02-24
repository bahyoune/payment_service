package com.microtest.PaymentService.service.async;

import com.microtest.PaymentService.service.PaymentService;
import com.microtest.event.OrderCreateEvent;
import com.microtest.event.OrderEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class PaymentConsumer {

    @Autowired
    private PaymentService paymentService;


    //old_clean_code: consume
    //new_clean_code: consumeOrderInKafka
    @KafkaListener(
            topics = "${app.kafka.topic.ordercreate}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void consumeOrderInKafka(OrderEvent event) {
        paymentService.consumeOrderInKafka(event);
    }

    //old_clean_code: consumeSaga
    //new_clean_code: sagaProcess
    @KafkaListener(
            topics = "${app.kafka.topic.order}",
            groupId = "${spring.kafka.consumer.group-id}")
    public void sagaProcess(OrderCreateEvent event) {
        paymentService.sagaProcess(event);
    }


}
