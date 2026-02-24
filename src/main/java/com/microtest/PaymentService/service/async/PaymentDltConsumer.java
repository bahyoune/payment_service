package com.microtest.PaymentService.service.async;

import com.microtest.PaymentService.service.PaymentService;
import com.microtest.event.OrderCreateEvent;
import com.microtest.event.OrderEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class PaymentDltConsumer {
    @Autowired
    private PaymentService paymentService;

    //old_clean_code: consumeDlt
    //new_clean_code: consumeOrderInKafkaDLT
    @KafkaListener(
            topics = "${app.kafka.dlt.ordercreate}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void consumeOrderInKafkaDLT(
            OrderEvent event,
            @Header(KafkaHeaders.EXCEPTION_MESSAGE) String error
    ) {
        paymentService.consumeOrderInKafkaDLT(event, error);
    }


    //old_clean_code: consumeSagaDlt
    //new_clean_code: sagaProcessDlt
    @KafkaListener(
            topics = "${app.kafka.dlt.order}",
            groupId = "${spring.kafka.consumer.group-id}"
    )
    public void sagaProcessDlt(
            OrderCreateEvent event,
            @Header(KafkaHeaders.EXCEPTION_MESSAGE) String error
    ) {
        paymentService.sagaProcessDlt(event, error);
    }
}
