package com.p3ngSPA.backend.models;

import com.fasterxml.jackson.annotation.JsonProperty;
public enum ConditionEnum {
    @JsonProperty("new")
    NEW,
    @JsonProperty("open_box")
    OPEN_BOX,
    @JsonProperty("refurbished")
    REFURBISHED,
    @JsonProperty("used")
    USED
}
