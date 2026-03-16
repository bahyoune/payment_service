package com.microtest.PaymentService.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.*;

import java.time.Instant;

@Entity
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Getter @Setter
public class ProcessedPayment {

    @Id
    private Long orderId;

    private Instant processedAt;

    private String status; // SUCCESS | FAILED

    private String errorMessage;


}
