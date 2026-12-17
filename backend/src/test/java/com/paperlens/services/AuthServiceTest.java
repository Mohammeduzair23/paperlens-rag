package com.paperlens.services;

import com.paperlens.dto.request.LoginRequest;
import com.paperlens.dto.request.RegisterRequest;
import com.paperlens.entities.User;
import com.paperlens.exceptions.EmailAlreadyUsedException;
import com.paperlens.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    UserRepository userRepository;
    @Mock
    PasswordEncoder passwordEncoder;
    @Mock
    JwtService jwtService;
    @InjectMocks
    AuthService authService;

    @Test
    void registerMapsUniqueConstraintViolationToConflict() {
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThrows(EmailAlreadyUsedException.class,
                () -> authService.register(new RegisterRequest("a@b.com", "password123")));
        verifyNoInteractions(jwtService);
    }

    @Test
    void registerNormalizesEmailSavesHashedPasswordAndReturnsToken() {
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(jwtService.generateToken("a@b.com")).thenReturn("tok");

        var response = authService.register(new RegisterRequest("  A@B.com ", "password123"));

        assertEquals("tok", response.token());
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertEquals("a@b.com", saved.getValue().getEmail());
        assertEquals("hashed", saved.getValue().getPassword());
    }

    @Test
    void loginWithWrongPasswordFails() {
        when(userRepository.findByEmail("a@b.com")).thenReturn(Optional.of(new User("a@b.com", "hashed")));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        assertThrows(BadCredentialsException.class,
                () -> authService.login(new LoginRequest("a@b.com", "wrong")));
    }

    @Test
    void loginIsCaseInsensitiveOnEmail() {
        when(userRepository.findByEmail("a@b.com")).thenReturn(Optional.of(new User("a@b.com", "hashed")));
        when(passwordEncoder.matches("password123", "hashed")).thenReturn(true);
        when(jwtService.generateToken("a@b.com")).thenReturn("tok");

        assertEquals("tok", authService.login(new LoginRequest("A@B.com", "password123")).token());
    }

    @Test
    void loginWithUnknownEmailFails() {
        when(userRepository.findByEmail("nobody@b.com")).thenReturn(Optional.empty());

        assertThrows(BadCredentialsException.class,
                () -> authService.login(new LoginRequest("nobody@b.com", "password123")));
        verifyNoInteractions(passwordEncoder);
    }
}