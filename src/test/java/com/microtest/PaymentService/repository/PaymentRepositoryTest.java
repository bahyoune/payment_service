package com.microtest.PaymentService.repository;

import com.microtest.PaymentService.entity.Payment;
import com.microtest.PaymentService.enums.PaymentStatus;
import com.microtest.PaymentService.support.TestEventFactory;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

@DataJpaTest(
        properties = "spring.cloud.config.enabled=false"
)
@ActiveProfiles("test")
public class PaymentRepositoryTest {

    @Autowired
    private PaymentRepository repository;

    @Test
    public void test_getPaymentByOrderIdAndStatus() {
        //GIVEN
        Payment initDatabase = TestEventFactory.payment_create();

        repository.save(initDatabase);

        //WHEN
        Optional<Payment> exist = repository.getPaymentByOrderIdAndStatus(1L, PaymentStatus.SUCCESS);

        //THEN
        Assertions.assertTrue(exist.isPresent());
    }

}
