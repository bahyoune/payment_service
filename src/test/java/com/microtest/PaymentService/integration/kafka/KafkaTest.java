package com.microtest.PaymentService.integration.kafka;


import com.microtest.PaymentService.entity.Payment;
import com.microtest.PaymentService.entity.ProcessedPayment;
import com.microtest.PaymentService.enums.PaymentStatus;
import com.microtest.PaymentService.repository.PaymentRepository;
import com.microtest.PaymentService.repository.ProcessedPaymentRepository;
import com.microtest.PaymentService.service.impl.PaymentServiceImpl;
import com.microtest.PaymentService.support.TestEventFactory;
import com.microtest.event.OrderCreateEvent;
import com.microtest.event.OrderEvent;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.Duration;
import java.util.List;

//ActiveProfiles: test
public class KafkaTest extends ContainerKafkaTest {


    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;


    @MockitoSpyBean
    private PaymentServiceImpl paymentService;
    @Autowired
    private PaymentRepository paymentRepository;
    @Autowired
    private ProcessedPaymentRepository idempotencyRepository;


    @Test
    public void test_sagaProcess_idempotency_notExist_amount_valid() {
        //GIVEN
        OrderCreateEvent event = TestEventFactory.orderCreateEvent_500();

        //WHEN
        kafkaTemplate.send("orders-topic3", event);

        Awaitility.await()
                .atMost(Duration.ofSeconds(5))
                .untilAsserted(() -> {

                    List<Payment> payments = paymentRepository.findAll();
                    var idempotency = idempotencyRepository.findByOrderId(2L);

                    Assertions.assertTrue(idempotency.isPresent());

                    Assertions.assertFalse(payments.isEmpty());
                    Assertions.assertEquals(PaymentStatus.SUCCESS, payments.getFirst().getStatus());

                });

    }

    @Test
    public void test_sagaProcess_idempotency_notExist_amount_notValid_dlt() {
        //GIVEN
        OrderCreateEvent event = TestEventFactory.orderCreateEvent_invalidPayment();


        kafkaTemplate.send("orders-topic3", event);

        //WHEN /THEN
        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                            var idempotency = idempotencyRepository.findByOrderId(1L);

                            Assertions.assertFalse(idempotency.isPresent());
                        }
                );
    }

    @Test
    public void test_sagaProcess_idempotency_exist_amount_valid() {
        //GIVEN
        ProcessedPayment idempotency = TestEventFactory.processedPayment_failed();
        idempotencyRepository.save(idempotency);


        OrderCreateEvent event = TestEventFactory.orderCreateEvent_invalidPayment();

        kafkaTemplate.send("orders-topic3", event);

        //WHEN /THEN
        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {

                            List<ProcessedPayment> idempotencys = idempotencyRepository.findAll();

                            Assertions.assertFalse(idempotencys.isEmpty());

                            Mockito.verify(paymentService, Mockito.never())
                                    .createPayment(Mockito.any(OrderCreateEvent.class), Mockito.anyBoolean());
                            Mockito.verify(paymentService, Mockito.never())
                                    .sagaProcessDlt(Mockito.any(OrderCreateEvent.class), Mockito.anyString());

                        }
                );

    }

    @Test
    public void test_consumeOrderInKafka() {
        //GIVEN
        var event = TestEventFactory.orderEvent();

        kafkaTemplate.send("orders-create", event);

        //WHEN /THEN
        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {

                            Mockito.verify(paymentService, Mockito.timeout(1))
                                    .consumeOrderInKafka(Mockito.any(OrderEvent.class));
                            Mockito.verify(paymentService, Mockito.never())
                                    .consumeOrderInKafkaDLT(Mockito.any(OrderEvent.class), Mockito.anyString());


                        }
                );

    }


    @Test
    public void test_consumeOrderInKafka_dlt() {
        //GIVEN
        var event = TestEventFactory.orderEvent_dlt();

        kafkaTemplate.send("orders-create", event);

        //WHEN /THEN
        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> {
                            Mockito.verify(paymentService, Mockito.timeout(1))
                                    .consumeOrderInKafkaDLT(Mockito.any(OrderEvent.class), Mockito.anyString());

                        }
                );

    }


}
