package com.p3ngSPA.backend.components;

import org.springframework.core.convert.converter.Converter;
import org.springframework.stereotype.Component;

import com.p3ngSPA.backend.models.ConditionEnum;

@Component
public class StringToConditionConverter implements Converter<String, ConditionEnum>{
    @Override
    public ConditionEnum convert(String source){
        return switch (source.toLowerCase()) {
            case "new" -> ConditionEnum.NEW;
            case "open_box" -> ConditionEnum.OPEN_BOX;
            case "refurbished" -> ConditionEnum.REFURBISHED;
            case "used" -> ConditionEnum.USED;
            default -> throw new IllegalArgumentException(
                "Invalid condition type: " + source
            );
        };
    }
    
}
