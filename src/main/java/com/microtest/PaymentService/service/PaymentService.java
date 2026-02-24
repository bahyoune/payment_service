package com.microtest.PaymentService.service;

import com.microtest.event.OrderCreateEvent;
import com.microtest.event.OrderEvent;
import com.microtest.event.PaymentStatusEvent;

public interface PaymentService {

    PaymentStatusEvent getPaymentStatus(Long orderId);

    void consumeOrderInKafka(OrderEvent event);

    void consumeOrderInKafkaDLT(OrderEvent event, String error);

    void sagaProcess(OrderCreateEvent event);

    void sagaProcessDlt(OrderCreateEvent event, String error);
}
