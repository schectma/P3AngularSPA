package com.p3ngSPA.backend.dto;

import com.p3ngSPA.backend.models.ConditionEnum;
import com.p3ngSPA.backend.models.SaleTypeEnum;

import lombok.Data;

@Data
public class ListingSummary {
    private final Long id;
    private final String name;
    private final ConditionEnum condition;
    private final Double price;
    private final String productName;
    private final String imageUrl;
    private final SaleTypeEnum saleType;
    private final Integer stockQuantity;
    private final Boolean isActive;
}
