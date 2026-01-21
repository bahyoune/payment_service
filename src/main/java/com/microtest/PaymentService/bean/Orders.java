package com.microtest.PaymentService.bean;

import com.microtest.PaymentService.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.List;

@Data
@Builder
@Entity
@Table(name = "ORDERS")
@NoArgsConstructor
@AllArgsConstructor
public class Orders {

    @Id
    @GeneratedValue
    private Long id;

    private String userId;
    private double amount;

    @Enumerated(EnumType.STRING)
    private OrderStatus status;

}
