package com.microtest.PaymentService.service;

import com.microtest.event.OrderCreateEvent;
import com.microtest.event.OrderEvent;
import com.microtest.event.PaymentStatusEvent;

public interface PaymentService {

    PaymentStatusEvent getResponseStatus(Long orderId);

    void consume(OrderEvent event);

    void consumeDLT(OrderEvent event, String error);

    void process(OrderCreateEvent event);

    void handleDlt(OrderCreateEvent event, String error);
}
