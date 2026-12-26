package com.tgecommerce.tg_ecommerce.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record UpdateUserRequest(
        @Email(message = "Email must be valid")
        @Size(max = 100, message = "Email must be at most 100 characters")
        String email,

        @Size(max = 100, message = "Full name must be at most 100 characters")
        String fullName,

        Boolean enabled
) {
}
