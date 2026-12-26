package com.p3ngSPA.backend.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CategoryRequest(@NotNull @Size(max = 100) String name){}
