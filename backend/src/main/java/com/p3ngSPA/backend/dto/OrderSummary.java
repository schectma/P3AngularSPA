package com.p3ngSPA.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OrderSummary(Long orderId, Long buyerId, List<Long> sellerIds, OrderStatus status,
                           BigDecimal total, Instant createdAt) {

    public enum OrderStatus {
        @JsonProperty("pending_payment") PENDING_PAYMENT,
        @JsonProperty("paid") PAID
    }
}
