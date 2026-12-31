package com.p3ngSPA.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @NotBlank String currentPassword,
        @Size(max = 50) String displayname,
        @Email @Size(max = 254) String email,
        @Size(min = 8, max = 72) String newPassword
) {}