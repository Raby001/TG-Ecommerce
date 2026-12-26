package com.tgecommerce.tg_ecommerce.user.service;

import com.tgecommerce.tg_ecommerce.common.exception.DuplicateResourceException;
import com.tgecommerce.tg_ecommerce.role.entity.Role;
import com.tgecommerce.tg_ecommerce.role.repository.RoleRepository;
import com.tgecommerce.tg_ecommerce.user.dto.AssignRoleRequest;
import com.tgecommerce.tg_ecommerce.user.dto.CreateUserRequest;
import com.tgecommerce.tg_ecommerce.user.dto.UpdateUserRequest;
import com.tgecommerce.tg_ecommerce.user.dto.UserResponse;
import com.tgecommerce.tg_ecommerce.user.entity.User;
import com.tgecommerce.tg_ecommerce.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void createUser_encodesPasswordAndNormalizesEmail() {
        Role ownerRole = new Role();
        ownerRole.setId(2L);
        ownerRole.setName("OWNER");

        when(userRepository.existsByUsername("owner1")).thenReturn(false);
        when(userRepository.existsByEmail("owner@example.com")).thenReturn(false);
        when(roleRepository.findById(2L)).thenReturn(Optional.of(ownerRole));
        when(passwordEncoder.encode("StrongPass123")).thenReturn("$2a$10$hash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(7L);
            return u;
        });

        UserResponse response = userService.createUser(
                new CreateUserRequest(" owner1 ", " OWNER@Example.com ", "StrongPass123", "Store Owner", 2L)
        );

        assertEquals(7L, response.id());
        assertEquals("owner1", response.username());
        assertEquals("owner@example.com", response.email());
        assertEquals("OWNER", response.role());
    }

    @Test
    void assignRole_updatesUserRole() {
        Role userRole = new Role();
        userRole.setId(1L);
        userRole.setName("USER");

        Role adminRole = new Role();
        adminRole.setId(3L);
        adminRole.setName("ADMIN");

        User existing = new User();
        existing.setId(5L);
        existing.setUsername("alice");
        existing.setEmail("alice@example.com");
        existing.setRole(userRole);

        when(userRepository.findByIdWithRole(5L)).thenReturn(Optional.of(existing));
        when(roleRepository.findById(3L)).thenReturn(Optional.of(adminRole));
        when(userRepository.save(existing)).thenReturn(existing);

        UserResponse updated = userService.assignRole(5L, new AssignRoleRequest(3L));

        assertEquals("ADMIN", updated.role());
    }

    @Test
    void updateUser_throwsWhenNewEmailAlreadyTaken() {
        Role userRole = new Role();
        userRole.setName("USER");

        User existing = new User();
        existing.setId(5L);
        existing.setEmail("alice@example.com");
        existing.setRole(userRole);

        when(userRepository.findByIdWithRole(5L)).thenReturn(Optional.of(existing));
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
                () -> userService.updateUser(5L, new UpdateUserRequest("taken@example.com", null, null)));
    }
}
