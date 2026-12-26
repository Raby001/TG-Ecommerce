package com.tgecommerce.tg_ecommerce.config;

import com.tgecommerce.tg_ecommerce.role.entity.Permission;
import com.tgecommerce.tg_ecommerce.role.entity.Role;
import com.tgecommerce.tg_ecommerce.role.entity.RolePermission;
import com.tgecommerce.tg_ecommerce.role.repository.PermissionRepository;
import com.tgecommerce.tg_ecommerce.role.repository.RolePermissionRepository;
import com.tgecommerce.tg_ecommerce.role.repository.RoleRepository;
import com.tgecommerce.tg_ecommerce.user.entity.User;
import com.tgecommerce.tg_ecommerce.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class RbacDataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String bootstrapAdminUsername;
    private final String bootstrapAdminEmail;
    private final String bootstrapAdminPassword;

    public RbacDataSeeder(
            RoleRepository roleRepository,
            PermissionRepository permissionRepository,
            RolePermissionRepository rolePermissionRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap-admin.username:admin}") String bootstrapAdminUsername,
            @Value("${app.bootstrap-admin.email:}") String bootstrapAdminEmail,
            @Value("${app.bootstrap-admin.password:}") String bootstrapAdminPassword
    ) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.bootstrapAdminUsername = bootstrapAdminUsername;
        this.bootstrapAdminEmail = bootstrapAdminEmail;
        this.bootstrapAdminPassword = bootstrapAdminPassword;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Role userRole = ensureRole("USER", "Standard customer account");
        Role ownerRole = ensureRole("OWNER", "Store owner managing products, categories, inventory, and orders");
        Role adminRole = ensureRole("ADMIN", "System administrator managing users, roles, and permissions");

        Map<String, Permission> permissions = new LinkedHashMap<>();
        Map<String, String> definitions = Map.ofEntries(
                Map.entry("USER_READ", "View user accounts"),
                Map.entry("USER_MANAGE", "Create, update, delete, and assign roles to users"),
                Map.entry("ROLE_READ", "View roles and permissions"),
                Map.entry("ROLE_MANAGE", "Create roles/permissions and manage role assignments"),
                Map.entry("PRODUCT_READ", "Browse products"),
                Map.entry("PRODUCT_CREATE", "Create products"),
                Map.entry("PRODUCT_UPDATE", "Update products and inventory"),
                Map.entry("PRODUCT_DELETE", "Delete products"),
                Map.entry("CATEGORY_READ", "Browse categories"),
                Map.entry("CATEGORY_MANAGE", "Create, update, and delete categories"),
                Map.entry("CART_MANAGE", "Manage personal shopping cart"),
                Map.entry("ORDER_CREATE", "Place orders"),
                Map.entry("ORDER_READ", "View orders"),
                Map.entry("ORDER_MANAGE", "Update order status and manage store orders")
        );

        for (Map.Entry<String, String> entry : definitions.entrySet()) {
            permissions.put(entry.getKey(), ensurePermission(entry.getKey(), entry.getValue()));
        }

        assignAll(userRole, permissions, List.of(
                "PRODUCT_READ", "CATEGORY_READ", "CART_MANAGE", "ORDER_CREATE", "ORDER_READ"
        ));

        assignAll(ownerRole, permissions, List.of(
                "PRODUCT_READ", "PRODUCT_CREATE", "PRODUCT_UPDATE", "PRODUCT_DELETE",
                "CATEGORY_READ", "CATEGORY_MANAGE", "ORDER_READ", "ORDER_MANAGE"
        ));

        assignAll(adminRole, permissions, List.copyOf(permissions.keySet()));

        seedBootstrapAdminIfConfigured(adminRole);
    }

    private Role ensureRole(String name, String description) {
        return roleRepository.findByName(name).orElseGet(() -> {
            Role role = new Role();
            role.setName(name);
            role.setDescription(description);
            return roleRepository.save(role);
        });
    }

    private Permission ensurePermission(String name, String description) {
        return permissionRepository.findByName(name).orElseGet(() -> {
            Permission permission = new Permission();
            permission.setName(name);
            permission.setDescription(description);
            return permissionRepository.save(permission);
        });
    }

    private void assignAll(Role role, Map<String, Permission> permissions, List<String> names) {
        for (String name : names) {
            Permission permission = permissions.get(name);
            if (!rolePermissionRepository.existsByRoleIdAndPermissionId(role.getId(), permission.getId())) {
                RolePermission rp = new RolePermission();
                rp.setRole(role);
                rp.setPermission(permission);
                rolePermissionRepository.save(rp);
            }
        }
    }

    private void seedBootstrapAdminIfConfigured(Role adminRole) {
        if (bootstrapAdminEmail.isBlank() || bootstrapAdminPassword.isBlank()) {
            return;
        }
        String normalizedEmail = bootstrapAdminEmail.trim().toLowerCase();
        String normalizedUsername = bootstrapAdminUsername.trim();
        if (userRepository.existsByEmail(normalizedEmail) || userRepository.existsByUsername(normalizedUsername)) {
            return;
        }

        User admin = new User();
        admin.setUsername(normalizedUsername);
        admin.setEmail(normalizedEmail);
        admin.setPassword(passwordEncoder.encode(bootstrapAdminPassword));
        admin.setFullName("System Administrator");
        admin.setEnabled(true);
        admin.setRole(adminRole);
        userRepository.save(admin);
    }
}
