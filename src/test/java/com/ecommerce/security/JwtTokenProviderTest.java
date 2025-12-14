package com.ecommerce.security;

import com.ecommerce.entity.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private JwtTokenProvider tokenProvider;
    private static final String SECRET = "test-secret-key-for-testing-purposes-minimum-32-characters";
    private static final long EXPIRATION = 3600000; // 1 hour

    @BeforeEach
    void setUp() {
        tokenProvider = new JwtTokenProvider(SECRET, EXPIRATION);
    }

    @Test
    void shouldGenerateValidToken() {
        UserPrincipal userPrincipal = UserPrincipal.create(User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .password("encoded")
                .role(User.UserRole.USER)
                .build());

        org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth =
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        userPrincipal, null, userPrincipal.getAuthorities());

        String token = tokenProvider.generateToken(auth);

        assertThat(token).isNotNull();
        assertThat(token.split("\\.")).hasSize(3); // JWT has 3 parts
    }

    @Test
    void shouldExtractUsernameFromToken() {
        UserPrincipal userPrincipal = UserPrincipal.create(User.builder()
                .id(1L)
                .username("john_doe")
                .email("john@example.com")
                .password("pass")
                .role(com.ecommerce.entity.User.UserRole.USER)
                .build());

        org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth =
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        userPrincipal, null, userPrincipal.getAuthorities());

        String token = tokenProvider.generateToken(auth);
        String username = tokenProvider.getUsernameFromToken(token);

        assertThat(username).isEqualTo("john_doe");
    }

    @Test
    void shouldExtractUserIdFromToken() {
        UserPrincipal userPrincipal = UserPrincipal.create(User.builder()
                .id(42L)
                .username("testuser")
                .email("test@example.com")
                .password("pass")
                .role(com.ecommerce.entity.User.UserRole.USER)
                .build());

        org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth =
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        userPrincipal, null, userPrincipal.getAuthorities());

        String token = tokenProvider.generateToken(auth);
        Long userId = tokenProvider.getUserIdFromToken(token);

        assertThat(userId).isEqualTo(42L);
    }

    @Test
    void shouldValidateCorrectToken() {
        UserPrincipal userPrincipal = UserPrincipal.create(User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .password("pass")
                .role(com.ecommerce.entity.User.UserRole.USER)
                .build());

        org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth =
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        userPrincipal, null, userPrincipal.getAuthorities());

        String token = tokenProvider.generateToken(auth);
        boolean isValid = tokenProvider.validateToken(token);

        assertTrue(isValid);
    }

    @Test
    void shouldRejectInvalidToken() {
        String invalidToken = "invalid.token.here";
        
        boolean isValid = tokenProvider.validateToken(invalidToken);
        
        assertFalse(isValid);
    }

    @Test
    void shouldRejectMalformedToken() {
        String malformedToken = "not.a.valid.jwt.token.format";
        
        boolean isValid = tokenProvider.validateToken(malformedToken);
        
        assertFalse(isValid);
    }

    @Test
    void shouldRejectTokenWithWrongSignature() {
        // Generate token with different secret
        JwtTokenProvider otherProvider = new JwtTokenProvider(
                "different-secret-key-for-testing-purposes-minimum-32-characters-long-enough", 
                EXPIRATION
        );
        
        UserPrincipal userPrincipal = UserPrincipal.create(User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .password("pass")
                .role(com.ecommerce.entity.User.UserRole.USER)
                .build());

        org.springframework.security.authentication.UsernamePasswordAuthenticationToken auth =
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        userPrincipal, null, userPrincipal.getAuthorities());

        String token = otherProvider.generateToken(auth);
        boolean isValid = tokenProvider.validateToken(token); // validating with different secret
        
        assertFalse(isValid);
    }
}

