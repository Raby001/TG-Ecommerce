package com.tgecommerce.tg_ecommerce.role.dto;

import com.tgecommerce.tg_ecommerce.role.entity.Permission;

public record PermissionResponse(
        Long id,
        String name,
        String description
) {
    public static PermissionResponse from(Permission permission) {
        return new PermissionResponse(
                permission.getId(),
                permission.getName(),
                permission.getDescription()
        );
    }
}
