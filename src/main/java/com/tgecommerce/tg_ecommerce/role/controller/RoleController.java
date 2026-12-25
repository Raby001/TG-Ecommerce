package com.tgecommerce.tg_ecommerce.role.controller;

import com.tgecommerce.tg_ecommerce.role.dto.CreateRoleRequest;
import com.tgecommerce.tg_ecommerce.role.dto.RoleResponse;
import com.tgecommerce.tg_ecommerce.role.service.RoleService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/roles")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }


    @PostMapping
    public ResponseEntity<RoleResponse> createRole(
            @Valid
            @RequestBody
            CreateRoleRequest request
    ){
        RoleResponse createRole = roleService.createRole(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(createRole);

    }

    @GetMapping
    public ResponseEntity<List<RoleResponse>> getAllRoles(){
        return ResponseEntity.ok(roleService.getAllRoles());
    }

    @GetMapping("/{id}")
    public ResponseEntity<RoleResponse> getRoleById(@PathVariable Long id) {
        return ResponseEntity.ok(roleService.getRoleById(id));
    }


}
