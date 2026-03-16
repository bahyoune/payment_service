package com.microtest.PaymentService.entity;

import com.microtest.PaymentService.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@Entity
@Table(name = "PAYMENT")
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    private static final long serialVersionID = 1L;


    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long orderId;
    private double amount;

    @Temporal(TemporalType.TIMESTAMP)
    private Date d0;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;
}
