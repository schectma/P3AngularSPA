package com.p3ngSPA.backend.components;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import com.p3ngSPA.backend.models.SaleTypeEnum;

@Component
public class StringToSaleTypeConverter implements Converter<String, SaleTypeEnum>{
    @Override
    public SaleTypeEnum convert(String source) {
        return switch (source.toLowerCase()) {
            case "fixed" -> SaleTypeEnum.FIXED;
            case "auction" -> SaleTypeEnum.AUCTION;
            default -> throw new IllegalArgumentException(
                "Invalid sale type: " + source
            );
        };
    }
}
