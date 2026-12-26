package com.tgecommerce.tg_ecommerce.role.service;

import com.tgecommerce.tg_ecommerce.common.exception.DuplicateResourceException;
import com.tgecommerce.tg_ecommerce.common.exception.ResourceNotFoundException;
import com.tgecommerce.tg_ecommerce.role.dto.AssignPermissionRequest;
import com.tgecommerce.tg_ecommerce.role.dto.CreateRoleRequest;
import com.tgecommerce.tg_ecommerce.role.dto.PermissionResponse;
import com.tgecommerce.tg_ecommerce.role.dto.RoleResponse;
import com.tgecommerce.tg_ecommerce.role.entity.Permission;
import com.tgecommerce.tg_ecommerce.role.entity.Role;
import com.tgecommerce.tg_ecommerce.role.entity.RolePermission;
import com.tgecommerce.tg_ecommerce.role.repository.PermissionRepository;
import com.tgecommerce.tg_ecommerce.role.repository.RolePermissionRepository;
import com.tgecommerce.tg_ecommerce.role.repository.RoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RoleService {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;

    public RoleService(
            RoleRepository roleRepository,
            PermissionRepository permissionRepository,
            RolePermissionRepository rolePermissionRepository
    ) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
    }

    @Transactional
    public RoleResponse createRole(CreateRoleRequest request) {
        String normalizedName = request.name().trim().toUpperCase();

        if (roleRepository.existsByName(normalizedName)) {
            throw new DuplicateResourceException("Role already exists: " + normalizedName);
        }

        Role role = new Role();
        role.setName(normalizedName);
        role.setDescription(request.description());

        Role savedRole = roleRepository.save(role);
        return RoleResponse.from(savedRole);
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> getAllRoles() {
        return roleRepository.findAll()
                .stream()
                .map(RoleResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public RoleResponse getRoleById(Long id) {
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found with id: " + id));
        return RoleResponse.from(role);
    }

    @Transactional
    public PermissionResponse assignPermissionToRole(Long roleId, AssignPermissionRequest request) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found with id: " + roleId));

        Permission permission = permissionRepository.findById(request.permissionId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Permission not found with id: " + request.permissionId()
                ));

        if (rolePermissionRepository.existsByRoleIdAndPermissionId(roleId, permission.getId())) {
            throw new DuplicateResourceException(
                    "Permission " + permission.getName() + " is already assigned to role " + role.getName()
            );
        }

        RolePermission rolePermission = new RolePermission();
        rolePermission.setRole(role);
        rolePermission.setPermission(permission);
        rolePermissionRepository.save(rolePermission);

        return PermissionResponse.from(permission);
    }

    @Transactional
    public void removePermissionFromRole(Long roleId, Long permissionId) {
        RolePermission rolePermission = rolePermissionRepository
                .findByRoleIdAndPermissionId(roleId, permissionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Permission " + permissionId + " is not assigned to role " + roleId
                ));
        rolePermissionRepository.delete(rolePermission);
    }

    @Transactional(readOnly = true)
    public List<PermissionResponse> getPermissionsByRoleId(Long roleId) {
        if (!roleRepository.existsById(roleId)) {
            throw new ResourceNotFoundException("Role not found with id: " + roleId);
        }

        return rolePermissionRepository.findAllByRoleIdWithPermission(roleId)
                .stream()
                .map(rp -> PermissionResponse.from(rp.getPermission()))
                .toList();
    }
}
