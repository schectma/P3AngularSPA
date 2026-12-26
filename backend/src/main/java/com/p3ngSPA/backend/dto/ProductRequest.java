package com.p3ngSPA.backend.dto;

import jakarta.validation.constraints.NotNull;

public record ProductRequest(@NotNull String name, @NotNull Long categoryId){}
