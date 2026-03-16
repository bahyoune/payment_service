package com.microtest.PaymentService.repository;

import com.microtest.PaymentService.entity.ProcessedPayment;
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
public class ProcessedPaymentRepositoryTest {

    @Autowired
    private ProcessedPaymentRepository repository;

    @Test
    public void test_findByOrderId() {
        //GIVEN
        ProcessedPayment initDatabase = TestEventFactory.processedPayment_failed();

        repository.save(initDatabase);

        //WHEN
       Optional<Long> result = repository.findByOrderId(1L);

        //THEN
        Assertions.assertTrue(result.isPresent());
    }

}
