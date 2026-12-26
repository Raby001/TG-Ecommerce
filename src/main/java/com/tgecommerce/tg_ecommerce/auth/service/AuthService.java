package com.tgecommerce.tg_ecommerce.auth.service;

import com.tgecommerce.tg_ecommerce.auth.dto.*;
import com.tgecommerce.tg_ecommerce.auth.entity.RefreshToken;
import com.tgecommerce.tg_ecommerce.auth.repository.RefreshTokenRepository;
import com.tgecommerce.tg_ecommerce.auth.security.CustomUserDetails;
import com.tgecommerce.tg_ecommerce.auth.security.JwtProperties;
import com.tgecommerce.tg_ecommerce.auth.security.JwtService;
import com.tgecommerce.tg_ecommerce.common.exception.DuplicateResourceException;
import com.tgecommerce.tg_ecommerce.common.exception.ResourceNotFoundException;
import com.tgecommerce.tg_ecommerce.common.exception.UnauthorizedException;
import com.tgecommerce.tg_ecommerce.role.entity.Role;
import com.tgecommerce.tg_ecommerce.role.repository.RolePermissionRepository;
import com.tgecommerce.tg_ecommerce.role.repository.RoleRepository;
import com.tgecommerce.tg_ecommerce.user.dto.UserResponse;
import com.tgecommerce.tg_ecommerce.user.entity.User;
import com.tgecommerce.tg_ecommerce.user.repository.UserRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

@Service
public class AuthService {

    private static final String DEFAULT_USER_ROLE = "USER";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RolePermissionRepository rolePermissionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            RolePermissionRepository rolePermissionRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            JwtProperties jwtProperties
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.rolePermissionRepository = rolePermissionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Username already exists: " + username);
        }
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("Email already exists: " + email);
        }

        Role defaultRole = roleRepository.findByName(DEFAULT_USER_ROLE)
                .orElseThrow(() -> new ResourceNotFoundException("Default role not found: " + DEFAULT_USER_ROLE));

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setEnabled(true);
        user.setRole(defaultRole);

        User savedUser = userRepository.save(user);
        CustomUserDetails userDetails = buildUserDetails(savedUser);
        return issueTokens(userDetails);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.identifier().trim(),
                        request.password()
                )
        );

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return issueTokens(userDetails);
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        String tokenHash = sha256Hex(request.refreshToken().trim());
        RefreshToken existing = refreshTokenRepository.findByTokenHashWithUserAndRole(tokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (existing.isRevoked() || existing.getExpiresAt().isBefore(Instant.now())) {
            throw new UnauthorizedException("Refresh token has expired or been revoked");
        }

        User user = existing.getUser();
        if (!user.isEnabled()) {
            throw new UnauthorizedException("User account is disabled");
        }

        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        CustomUserDetails userDetails = buildUserDetails(user);
        return issueTokens(userDetails);
    }

    @Transactional
    public void logout(LogoutRequest request) {
        String tokenHash = sha256Hex(request.refreshToken().trim());
        refreshTokenRepository.findByTokenHashWithUserAndRole(tokenHash)
                .ifPresent(token -> {
                    token.setRevoked(true);
                    refreshTokenRepository.save(token);
                });
    }

    private CustomUserDetails buildUserDetails(User user) {
        List<String> permissions = rolePermissionRepository
                .findAllByRoleIdWithPermission(user.getRole().getId())
                .stream()
                .map(rp -> rp.getPermission().getName())
                .toList();
        return new CustomUserDetails(user, permissions);
    }

    private AuthResponse issueTokens(CustomUserDetails userDetails) {
        String accessToken = jwtService.generateAccessToken(userDetails);
        String rawRefreshToken = generateOpaqueToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setTokenHash(sha256Hex(rawRefreshToken));
        refreshToken.setUser(userDetails.getUser());
        refreshToken.setExpiresAt(Instant.now().plusMillis(jwtProperties.getRefreshExpirationMs()));
        refreshToken.setRevoked(false);
        refreshTokenRepository.save(refreshToken);

        return AuthResponse.bearer(
                accessToken,
                rawRefreshToken,
                jwtService.getAccessExpirationSeconds(),
                UserResponse.from(userDetails.getUser())
        );
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm not available", ex);
        }
    }
}
