package com.tgecommerce.tg_ecommerce.auth.security;

import com.tgecommerce.tg_ecommerce.role.entity.Permission;
import com.tgecommerce.tg_ecommerce.role.entity.Role;
import com.tgecommerce.tg_ecommerce.role.entity.RolePermission;
import com.tgecommerce.tg_ecommerce.role.repository.RolePermissionRepository;
import com.tgecommerce.tg_ecommerce.user.entity.User;
import com.tgecommerce.tg_ecommerce.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RolePermissionRepository rolePermissionRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    @Test
    void loadUserByUsername_populatesRoleAndPermissionAuthorities() {
        Role ownerRole = new Role();
        ownerRole.setId(2L);
        ownerRole.setName("OWNER");

        User user = new User();
        user.setId(5L);
        user.setUsername("bob");
        user.setEmail("bob@example.com");
        user.setPassword("hashed");
        user.setEnabled(true);
        user.setRole(ownerRole);

        Permission p1 = new Permission();
        p1.setName("PRODUCT_CREATE");
        Permission p2 = new Permission();
        p2.setName("ORDER_MANAGE");

        RolePermission rp1 = new RolePermission();
        rp1.setRole(ownerRole);
        rp1.setPermission(p1);

        RolePermission rp2 = new RolePermission();
        rp2.setRole(ownerRole);
        rp2.setPermission(p2);

        when(userRepository.findByEmailOrUsernameWithRole("bob@example.com"))
                .thenReturn(Optional.of(user));
        when(rolePermissionRepository.findAllByRoleIdWithPermission(2L))
                .thenReturn(List.of(rp1, rp2));

        UserDetails details = userDetailsService.loadUserByUsername("  bob@example.com  ");

        Set<String> authorities = details.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        assertEquals(Set.of("ROLE_OWNER", "PRODUCT_CREATE", "ORDER_MANAGE"), authorities);
    }

    @Test
    void loadUserByUsername_throwsWhenNotFound() {
        when(userRepository.findByEmailOrUsernameWithRole("unknown"))
                .thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("unknown"));
    }
}
