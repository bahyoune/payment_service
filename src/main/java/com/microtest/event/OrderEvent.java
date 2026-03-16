package com.microtest.event;

import lombok.Builder;

@Builder
public record OrderEvent(
        Long orderId,
        String userId,
        double amount
) { }
