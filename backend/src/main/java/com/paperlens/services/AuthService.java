package com.paperlens.services;

import com.paperlens.dto.request.LoginRequest;
import com.paperlens.dto.request.RegisterRequest;
import com.paperlens.dto.response.AuthResponse;
import com.paperlens.entities.User;
import com.paperlens.exceptions.EmailAlreadyUsedException;
import com.paperlens.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

// No @Transactional: BCrypt takes ~100ms and must not hold a DB connection; each repository call has its own transaction.
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        String passwordHash = passwordEncoder.encode(request.password());
        User user;
        try {
            // The unique constraint is the single source of truth: no check-then-insert race.
            user = userRepository.save(new User(email, passwordHash));
        } catch (DataIntegrityViolationException e) {
            throw new EmailAlreadyUsedException(email);
        }
        return tokenFor(user);
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(normalize(request.email()))
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        return tokenFor(user);
    }

    private AuthResponse tokenFor(User user) {
        return new AuthResponse(jwtService.generateToken(user.getId(), user.getEmail()));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT); // ROOT: default-locale lowercasing breaks in e.g. Turkish
    }
}