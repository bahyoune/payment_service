package com.microtest.PaymentService.config.kafka;

import com.microtest.PaymentService.handlingError.InvalidAmountException;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaTopicConfig {

    @Value("${app.kafka.topic.order}")
    private String topics;
    @Value("${app.kafka.topic.partition}")
    private int partition_topic;
    @Value("${app.kafka.topic.replicate}")
    private short replicate_topic;

    @Value("${app.kafka.dlt.order}")
    private String topicsDLT;
    @Value("${app.kafka.dlt.partition}")
    private int partition_DLT;
    @Value("${app.kafka.dlt.replicate}")
    private short replicate_DLT;


    @Bean
    public NewTopic orderTopic() {
        return new NewTopic(topics,
                partition_topic,
                replicate_topic);
    }

    @Bean
    public NewTopic orderTopicDLT() {
        return new NewTopic(topicsDLT,
                partition_DLT,
                replicate_DLT);
    }


    @Bean
    public DefaultErrorHandler errorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {
        DeadLetterPublishingRecoverer recoverer =
                new DeadLetterPublishingRecoverer(kafkaTemplate);

        DefaultErrorHandler handler =
                new DefaultErrorHandler(
                        recoverer,
                        new FixedBackOff(1000L, 3) // no retry
                );

        //  Mark business exceptions as NON-retryable
        handler.addNotRetryableExceptions(
                InvalidAmountException.class
        );

        return handler;
    }

}
