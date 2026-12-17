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

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.email());
        String passwordHash = passwordEncoder.encode(request.password());
        try {
            // The unique constraint is the single source of truth: no check-then-insert race.
            userRepository.save(new User(email, passwordHash));
        } catch (DataIntegrityViolationException e) {
            throw new EmailAlreadyUsedException(email);
        }
        return tokenFor(email);
    }

    public AuthResponse login(LoginRequest request) {
        String email = normalize(request.email());
        User user = userRepository.findByEmail(email)
                .filter(u -> passwordEncoder.matches(request.password(), u.getPassword()))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        return tokenFor(user.getEmail());
    }

    private AuthResponse tokenFor(String email) {
        return new AuthResponse(jwtService.generateToken(email));
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT); // ROOT: default-locale lowercasing breaks in e.g. Turkish
    }
}