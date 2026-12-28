package com.p3ngSPA.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record BidRequest(
        @NotNull Long userId,
        @NotNull @Positive Double amount
) {}
