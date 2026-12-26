package com.tgecommerce.tg_ecommerce.role.dto;

import com.tgecommerce.tg_ecommerce.role.entity.Role;

public record RoleResponse(
        Long id,
        String name,
        String description
) {
    public static RoleResponse from(Role role) {
        return new RoleResponse(
                role.getId(),
                role.getName(),
                role.getDescription()
        );
    }
}
