package com.paperlens.services;

import com.paperlens.config.AuthenticatedUser;
import com.paperlens.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

/** Issues and reads access tokens: subject = user id (immutable), plus an "email" claim for display. */
@Service
public class JwtService {

    private static final String EMAIL_CLAIM = "email";

    private final SecretKey key;
    private final JwtParser parser; // thread-safe, so built once instead of on every request
    private final long expirationMs;

    // Not Lombok: the constructor derives the key and builds the parser.
    public JwtService(JwtProperties properties) {
        this.key = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
        this.parser = Jwts.parser().verifyWith(key).build();
        this.expirationMs = properties.expirationMs();
    }

    public String generateToken(UUID userId, String email) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(userId.toString())
                .claim(EMAIL_CLAIM, email)
                .issuedAt(new Date(now))
                .expiration(new Date(now + expirationMs))
                .signWith(key)
                .compact();
    }

    /** Returns the user if the token is valid, unexpired and well-formed; otherwise empty (including old email-subject tokens). */
    public Optional<AuthenticatedUser> parse(String token) {
        try {
            Claims claims = parser.parseSignedClaims(token).getPayload();
            String email = claims.get(EMAIL_CLAIM, String.class);
            if (claims.getSubject() == null || email == null) {
                return Optional.empty();
            }
            return Optional.of(new AuthenticatedUser(UUID.fromString(claims.getSubject()), email));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}