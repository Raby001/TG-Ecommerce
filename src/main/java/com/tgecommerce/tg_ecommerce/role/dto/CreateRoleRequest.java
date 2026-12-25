package com.tgecommerce.tg_ecommerce.role.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateRoleRequest(

        @NotBlank(message = "Role name is required")
        @Size(max = 25, message = "Role name must be at most 25 characters")
        String name,

        @Size(max = 255, message = "Description must be at most 255 characters")
        String description
) { }
