package com.p3ngSPA.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderDetail(Long orderId, Long buyerId, List<Long> sellerIds,
                          OrderSummary.OrderStatus status, BigDecimal total,
                          Instant createdAt, List<Item> items) {

    public record Item(Long listingId, Long sellerId, String title, Integer quantity, BigDecimal price) {}
}
