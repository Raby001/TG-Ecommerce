package com.tgecommerce.tg_ecommerce.auth.security;

import com.tgecommerce.tg_ecommerce.role.entity.Role;
import com.tgecommerce.tg_ecommerce.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String TEST_SECRET = Base64.getEncoder()
            .encodeToString("tg-ecommerce-unit-test-secret-key-at-least-32-bytes".getBytes());

    private JwtService jwtService;
    private CustomUserDetails userDetails;

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        props.setSecret(TEST_SECRET);
        props.setExpirationMs(60_000L);
        props.setRefreshExpirationMs(300_000L);
        jwtService = new JwtService(props);

        Role role = new Role();
        role.setId(1L);
        role.setName("ADMIN");

        User user = new User();
        user.setId(10L);
        user.setUsername("alice");
        user.setEmail("alice@example.com");
        user.setPassword("encoded");
        user.setEnabled(true);
        user.setRole(role);

        userDetails = new CustomUserDetails(user, List.of("USER_READ", "ROLE_MANAGE"));
    }

    @Test
    void generateAndValidateAccessToken_succeedsForEnabledMatchingUser() {
        String token = jwtService.generateAccessToken(userDetails);

        assertEquals("alice", jwtService.extractUsername(token));
        assertTrue(jwtService.isAccessTokenValid(token, userDetails));
        assertEquals(60L, jwtService.getAccessExpirationSeconds());
    }

    @Test
    void isAccessTokenValid_returnsFalseWhenUserDisabled() {
        String token = jwtService.generateAccessToken(userDetails);
        userDetails.getUser().setEnabled(false);

        assertFalse(jwtService.isAccessTokenValid(token, userDetails));
    }

    @Test
    void isAccessTokenValid_returnsFalseWhenTokenTampered() {
        String token = jwtService.generateAccessToken(userDetails);
        String tampered = token.substring(0, token.length() - 4) + "AAAA";

        assertFalse(jwtService.isAccessTokenValid(tampered, userDetails));
    }

    @Test
    void isAccessTokenValid_returnsFalseWhenExpired() {
        JwtProperties expiredProps = new JwtProperties();
        expiredProps.setSecret(TEST_SECRET);
        expiredProps.setExpirationMs(-1_000L);
        JwtService expiredJwtService = new JwtService(expiredProps);

        String expiredToken = expiredJwtService.generateAccessToken(userDetails);

        assertFalse(jwtService.isAccessTokenValid(expiredToken, userDetails));
    }

    @Test
    void constructor_throwsWhenSecretTooShort() {
        JwtProperties weakProps = new JwtProperties();
        weakProps.setSecret(Base64.getEncoder().encodeToString("short".getBytes()));

        assertThrows(IllegalStateException.class, () -> new JwtService(weakProps));
    }
}
