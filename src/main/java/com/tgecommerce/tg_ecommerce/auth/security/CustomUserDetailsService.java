package com.tgecommerce.tg_ecommerce.auth.security;

import com.tgecommerce.tg_ecommerce.role.repository.RolePermissionRepository;
import com.tgecommerce.tg_ecommerce.user.entity.User;
import com.tgecommerce.tg_ecommerce.user.repository.UserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final RolePermissionRepository rolePermissionRepository;

    public CustomUserDetailsService(
            UserRepository userRepository,
            RolePermissionRepository rolePermissionRepository
    ) {
        this.userRepository = userRepository;
        this.rolePermissionRepository = rolePermissionRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String identifier) throws UsernameNotFoundException {
        User user = userRepository.findByEmailOrUsernameWithRole(identifier.trim())
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + identifier));

        List<String> permissions = rolePermissionRepository
                .findAllByRoleIdWithPermission(user.getRole().getId())
                .stream()
                .map(rp -> rp.getPermission().getName())
                .toList();

        return new CustomUserDetails(user, permissions);
    }
}
