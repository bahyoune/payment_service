package com.microtest.PaymentService.service;

import com.microtest.event.PaymentStatusEvent;

public interface PaymentService {

    PaymentStatusEvent getResponseStatus(Long orderId);

}
