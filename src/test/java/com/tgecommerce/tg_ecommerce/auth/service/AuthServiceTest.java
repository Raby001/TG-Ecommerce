package com.tgecommerce.tg_ecommerce.auth.service;

import com.tgecommerce.tg_ecommerce.auth.dto.AuthResponse;
import com.tgecommerce.tg_ecommerce.auth.dto.LogoutRequest;
import com.tgecommerce.tg_ecommerce.auth.dto.RefreshTokenRequest;
import com.tgecommerce.tg_ecommerce.auth.dto.RegisterRequest;
import com.tgecommerce.tg_ecommerce.auth.entity.RefreshToken;
import com.tgecommerce.tg_ecommerce.auth.repository.RefreshTokenRepository;
import com.tgecommerce.tg_ecommerce.auth.security.JwtProperties;
import com.tgecommerce.tg_ecommerce.auth.security.JwtService;
import com.tgecommerce.tg_ecommerce.common.exception.DuplicateResourceException;
import com.tgecommerce.tg_ecommerce.common.exception.UnauthorizedException;
import com.tgecommerce.tg_ecommerce.role.entity.Role;
import com.tgecommerce.tg_ecommerce.role.repository.RolePermissionRepository;
import com.tgecommerce.tg_ecommerce.role.repository.RoleRepository;
import com.tgecommerce.tg_ecommerce.user.entity.User;
import com.tgecommerce.tg_ecommerce.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private RolePermissionRepository rolePermissionRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private AuthenticationManager authenticationManager;

    private AuthService authService;
    private Role userRole;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        props.setSecret(Base64.getEncoder().encodeToString("tg-ecommerce-unit-test-secret-key-at-least-32-bytes".getBytes()));
        props.setExpirationMs(900_000L);
        props.setRefreshExpirationMs(604_800_000L);
        JwtService jwtService = new JwtService(props);

        authService = new AuthService(
                userRepository,
                roleRepository,
                rolePermissionRepository,
                refreshTokenRepository,
                passwordEncoder,
                authenticationManager,
                jwtService,
                props
        );

        userRole = new Role();
        userRole.setId(1L);
        userRole.setName("USER");
    }

    @Test
    void register_createsUserWithEncodedPasswordAndStoresHashedRefreshToken() {
        RegisterRequest request = new RegisterRequest("alice", "Alice@Example.com", "SecretPass123", "Alice");

        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(false);
        when(roleRepository.findByName("USER")).thenReturn(Optional.of(userRole));
        when(passwordEncoder.encode("SecretPass123")).thenReturn("$2a$10$encoded");
        when(rolePermissionRepository.findAllByRoleIdWithPermission(1L)).thenReturn(List.of());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(99L);
            return u;
        });

        AuthResponse response = authService.register(request);

        assertNotNull(response.accessToken());
        assertNotNull(response.refreshToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals("USER", response.user().role());
        assertEquals("alice@example.com", response.user().email());

        ArgumentCaptor<RefreshToken> tokenCaptor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(refreshTokenRepository).save(tokenCaptor.capture());
        assertNotEquals(response.refreshToken(), tokenCaptor.getValue().getTokenHash());
        assertEquals(64, tokenCaptor.getValue().getTokenHash().length());
    }

    @Test
    void register_throwsOnDuplicateEmail() {
        RegisterRequest request = new RegisterRequest("alice", "alice@example.com", "SecretPass123", "Alice");
        when(userRepository.existsByUsername("alice")).thenReturn(false);
        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> authService.register(request));
    }

    @Test
    void refresh_rotatesValidToken() {
        User user = new User();
        user.setId(1L);
        user.setUsername("alice");
        user.setEmail("alice@example.com");
        user.setEnabled(true);
        user.setRole(userRole);

        RefreshToken stored = new RefreshToken();
        stored.setUser(user);
        stored.setRevoked(false);
        stored.setExpiresAt(Instant.now().plusSeconds(3600));

        when(refreshTokenRepository.findByTokenHashWithUserAndRole(anyString())).thenReturn(Optional.of(stored));
        when(rolePermissionRepository.findAllByRoleIdWithPermission(1L)).thenReturn(List.of());

        AuthResponse refreshed = authService.refresh(new RefreshTokenRequest("raw-refresh-token"));

        assertTrue(stored.isRevoked());
        assertNotNull(refreshed.accessToken());
        assertNotNull(refreshed.refreshToken());
        verify(refreshTokenRepository, times(2)).save(any(RefreshToken.class));
    }

    @Test
    void refresh_throwsWhenTokenRevoked() {
        User user = new User();
        user.setEnabled(true);
        user.setRole(userRole);

        RefreshToken revokedToken = new RefreshToken();
        revokedToken.setUser(user);
        revokedToken.setRevoked(true);
        revokedToken.setExpiresAt(Instant.now().plusSeconds(3600));

        when(refreshTokenRepository.findByTokenHashWithUserAndRole(anyString()))
                .thenReturn(Optional.of(revokedToken));

        assertThrows(UnauthorizedException.class,
                () -> authService.refresh(new RefreshTokenRequest("raw-refresh-token")));
    }

    @Test
    void logout_revokesToken() {
        RefreshToken token = new RefreshToken();
        token.setRevoked(false);

        when(refreshTokenRepository.findByTokenHashWithUserAndRole(anyString()))
                .thenReturn(Optional.of(token));

        authService.logout(new LogoutRequest("raw-refresh-token"));

        assertTrue(token.isRevoked());
        verify(refreshTokenRepository).save(token);
    }
}
