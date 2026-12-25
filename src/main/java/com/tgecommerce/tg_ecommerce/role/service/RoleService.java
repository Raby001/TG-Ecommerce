package com.tgecommerce.tg_ecommerce.role.service;

import com.tgecommerce.tg_ecommerce.common.exception.DuplicateResourceException;
import com.tgecommerce.tg_ecommerce.common.exception.ResourceNotFoundException;
import com.tgecommerce.tg_ecommerce.role.dto.CreateRoleRequest;
import com.tgecommerce.tg_ecommerce.role.dto.RoleResponse;
import com.tgecommerce.tg_ecommerce.role.entity.Role;
import com.tgecommerce.tg_ecommerce.role.repository.RoleRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RoleService {

    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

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

    public List<RoleResponse> getAllRoles() {
        return roleRepository.findAll()
                .stream()
                .map(RoleResponse::from)
                .toList();
    }

    public RoleResponse getRoleById(Long id) {
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Role not found with id: " + id));
        return RoleResponse.from(role);
    }
}