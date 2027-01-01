package com.p3ngSPA.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AddCartItemRequest(@NotNull Long listingId, @NotNull @Min(1) Integer quantity) {}
