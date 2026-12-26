package com.tgecommerce.tg_ecommerce.role.dto;

import jakarta.validation.constraints.NotNull;

public record AssignPermissionRequest(
        @NotNull(message = "Permission ID is required")
        Long permissionId
) {
}
