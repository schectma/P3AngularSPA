package com.p3ngSPA.backend.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(Long cartId, List<Item> items) {

    public record Item(Long itemId, Long listingId, String title, BigDecimal price,
                       Integer quantity, Integer stock, String imageUrl) {}
}
