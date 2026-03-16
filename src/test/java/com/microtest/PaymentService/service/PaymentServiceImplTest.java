package com.microtest.PaymentService.service;

import com.microtest.PaymentService.entity.Payment;
import com.microtest.PaymentService.entity.ProcessedPayment;
import com.microtest.PaymentService.kafka.KafkaPublish;
import com.microtest.PaymentService.repository.PaymentRepository;
import com.microtest.PaymentService.repository.ProcessedPaymentRepository;
import com.microtest.PaymentService.service.impl.PaymentServiceImpl;
import com.microtest.PaymentService.support.TestEventFactory;
import com.microtest.event.OrderCreateEvent;
import com.microtest.event.PaymentStatusEvent;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

@ExtendWith(MockitoExtension.class)
public class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private ProcessedPaymentRepository processedPaymentRepository;

    @Mock
    private KafkaPublish kafkaPublish;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    @Test
    public void test_getPaymentStatus_success() {
        //GIVEN
        Payment payment = TestEventFactory.payment();

        Mockito.when(paymentRepository.getPaymentByOrderIdAndStatus(Mockito.anyLong(), Mockito.any()))
                .thenReturn(Optional.of(payment));


        //WHEN
        var result = paymentService.getPaymentStatus(1L);

        //THEN
        Assertions.assertEquals(1L, result.OrderId());
        Assertions.assertEquals("SUCCESS", result.reason());
    }

    @Test
    public void test_getPaymentStatus_failure() {
        //GIVEN
        Mockito.when(paymentRepository.getPaymentByOrderIdAndStatus(Mockito.anyLong(), Mockito.any()))
                .thenReturn(Optional.empty());

        //WHEN
        var result = paymentService.getPaymentStatus(1L);

        //THEN
        Assertions.assertEquals(1L, result.OrderId());
        Assertions.assertEquals("FAILURE", result.reason());
    }

    @Test
    public void test_sagaProcess_idempotency_notExist_amount_valid() {
        //GIVEN
        OrderCreateEvent event = TestEventFactory.orderCreateEvent_500();

        Mockito.when(processedPaymentRepository.findByOrderId(Mockito.anyLong()))
                .thenReturn(Optional.empty());

        //WHEN
        paymentService.sagaProcess(event);

        //THEN
        Mockito.verify(kafkaPublish, Mockito.timeout(1))
                .publishPaymentResult(Mockito.anyString(), Mockito.anyBoolean(), Mockito.any(PaymentStatusEvent.class));

    }

    @Test
    public void test_sagaProcess_idempotency_notExist_amount_not_valid() {
        //GIVEN
        OrderCreateEvent event = TestEventFactory.orderCreateEvent_invalidPayment();

        Mockito.when(processedPaymentRepository.findByOrderId(Mockito.anyLong()))
                .thenReturn(Optional.of(1L));

        //WHEN /THEN
        paymentService.sagaProcess(event);

        Mockito.verify(kafkaPublish, Mockito.never())
                .publishPaymentResult(Mockito.anyString(), Mockito.anyBoolean(), Mockito.any(PaymentStatusEvent.class));

    }

    @Test
    public void test_sagaProcess_idempotency_exist() {
        //GIVEN
        OrderCreateEvent event = TestEventFactory.orderCreateEvent_500();

        Mockito.when(processedPaymentRepository.findByOrderId(Mockito.anyLong()))
                .thenReturn(Optional.of(1L));

        //WHEN
        paymentService.sagaProcess(event);

        //THEN
        Mockito.verify(kafkaPublish, Mockito.never())
                .publishPaymentResult(Mockito.anyString(), Mockito.anyBoolean(), Mockito.any(PaymentStatusEvent.class));

    }

    @Test
    public void test_sagaProcessDlt_idempotency_notExist() {
        //GIVEN
        OrderCreateEvent event = TestEventFactory.orderCreateEvent_500();

        Mockito.when(processedPaymentRepository.findByOrderId(Mockito.anyLong()))
                .thenReturn(Optional.empty());

        //WHEN
        paymentService.sagaProcessDlt(event, "ERROR");

        //THEN
        Mockito.verify(kafkaPublish, Mockito.timeout(1))
                .publishPaymentResult(Mockito.anyString(), Mockito.anyBoolean(), Mockito.any(PaymentStatusEvent.class));

    }

    @Test
    public void test_sagaProcessDlt_idempotency_exist() {
        //GIVEN
        OrderCreateEvent event = TestEventFactory.orderCreateEvent_500();

        Mockito.when(processedPaymentRepository.findByOrderId(Mockito.anyLong()))
                .thenReturn(Optional.of(1L));

        //WHEN
        paymentService.sagaProcessDlt(event, "ERROR");

        //THEN
        Mockito.verify(kafkaPublish, Mockito.never())
                .publishPaymentResult(Mockito.anyString(), Mockito.anyBoolean(), Mockito.any(PaymentStatusEvent.class));

    }

    @Test
    public void test_createPayment() {
        //GIVEN
        OrderCreateEvent event = TestEventFactory.orderCreateEvent_500();

        //WHEN
        paymentService.createPayment(event, true);

        //THEN
        Mockito.verify(paymentRepository, Mockito.timeout(1))
                .save(Mockito.any(Payment.class));
    }

    @Test
    public void test_createIdempotency() {
        //GIVEN /WHEN
        paymentService.createIdempotency(1L, true, "Payment is Proccess");

        //THEN
        Mockito.verify(processedPaymentRepository, Mockito.timeout(1))
                .save(Mockito.any(ProcessedPayment.class));
    }

}
