package com.tgecommerce.tg_ecommerce.role.service;

import com.tgecommerce.tg_ecommerce.common.exception.DuplicateResourceException;
import com.tgecommerce.tg_ecommerce.role.dto.CreatePermissionRequest;
import com.tgecommerce.tg_ecommerce.role.dto.PermissionResponse;
import com.tgecommerce.tg_ecommerce.role.entity.Permission;
import com.tgecommerce.tg_ecommerce.role.repository.PermissionRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PermissionService {

    private final PermissionRepository permissionRepository;

    public PermissionService(PermissionRepository permissionRepository) {
        this.permissionRepository = permissionRepository;
    }

    public PermissionResponse createPermission(CreatePermissionRequest request) {
        String normalizedName = request.name().trim().toUpperCase();

        if (permissionRepository.existsByName(normalizedName)) {
            throw new DuplicateResourceException("Permission already exists: " + normalizedName);
        }

        Permission permission = new Permission();
        permission.setName(normalizedName);
        permission.setDescription(request.description());

        Permission savedPermission = permissionRepository.save(permission);
        return PermissionResponse.from(savedPermission);
    }

    public List<PermissionResponse> getAllPermissions() {
        return permissionRepository.findAll()
                .stream()
                .map(PermissionResponse::from)
                .toList();
    }
}