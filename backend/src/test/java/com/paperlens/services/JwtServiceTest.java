package com.paperlens.services;

import com.paperlens.config.JwtProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String SECRET = "test-secret-test-secret-test-secret-123";

    private static JwtService serviceWith(String secret, long expirationMs) {
        return new JwtService(new JwtProperties(secret, expirationMs));
    }

    @Test
    void validTokenReturnsEmail() {
        JwtService jwt = serviceWith(SECRET, 60_000);
        String token = jwt.generateToken("a@b.com");
        assertEquals("a@b.com", jwt.extractEmail(token).orElseThrow());
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwt = serviceWith(SECRET, -1_000);
        assertTrue(jwt.extractEmail(jwt.generateToken("a@b.com")).isEmpty());
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtService other = serviceWith("another-secret-another-secret-12345", 60_000);
        JwtService jwt = serviceWith(SECRET, 60_000);
        assertTrue(jwt.extractEmail(other.generateToken("a@b.com")).isEmpty());
    }

    @Test
    void garbageIsRejected() {
        JwtService jwt = serviceWith(SECRET, 60_000);
        assertTrue(jwt.extractEmail("not-a-jwt").isEmpty());
    }
}