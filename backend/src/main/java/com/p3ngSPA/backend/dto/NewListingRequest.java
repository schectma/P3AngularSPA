package com.p3ngSPA.backend.dto;

import java.time.OffsetDateTime;

import com.p3ngSPA.backend.models.ConditionEnum;
import com.p3ngSPA.backend.models.SaleTypeEnum;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record NewListingRequest(
        @NotNull Long productId,
        @NotBlank @Size(max = 100) String name,
        @Size(max = 1000) String description,
        @NotNull @Positive Double price,
        @NotNull @Min(0) Integer stockQuantity,
        @Size(max = 500) String imageUrl,
        @NotNull ConditionEnum condition,
        @NotNull SaleTypeEnum saleType,
        OffsetDateTime auctionEndsAt
) {}
