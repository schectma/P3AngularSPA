package com.p3ngSPA.backend.models;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum SaleTypeEnum {
    @JsonProperty("fixed")
    FIXED,
    @JsonProperty("auction")
    AUCTION
}
