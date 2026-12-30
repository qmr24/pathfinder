package com.pathfinder.backend.auth.service;

import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    private final AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final AuthService service = new AuthService(
            authenticationManager, userRepository, new com.pathfinder.backend.security.AttemptLimiter());

    @Test
    void successfulLoginNormalizesEmailAndReturnsOnlySafeUserFields() {
        UUID id = UUID.randomUUID();
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getEmail()).thenReturn("student@example.com");
        when(user.getRole()).thenReturn("STUDENT");
        Authentication authenticated = UsernamePasswordAuthenticationToken.authenticated(
                "student@example.com", null, java.util.List.of());
        when(authenticationManager.authenticate(any())).thenReturn(authenticated);
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(user));

        AuthService.LoginResult result = service.login(" Student@Example.com ", "submitted-password", null);

        assertEquals(id, result.user().id());
        assertEquals("student@example.com", result.user().email());
        assertEquals("STUDENT", result.user().role());
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
        verify(userRepository).findByEmail("student@example.com");
    }

    @Test
    void invalidCredentialsArePropagatedWithoutLookingUpUserDetails() {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("internal authentication detail"));

        BadCredentialsException exception = assertThrows(BadCredentialsException.class,
                () -> service.login("student@example.com", "wrong-password", null));

        assertEquals("internal authentication detail", exception.getMessage());
        verifyNoInteractions(userRepository);
    }

    @Test
    void lockingOneAddressDoesNotLockTheAccountForOthers() {
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("no"));
        for (int i = 0; i < 5; i++) {
            assertThrows(BadCredentialsException.class,
                    () -> service.login("student@example.com", "wrong", "203.0.113.1"));
        }
        assertThrows(com.pathfinder.backend.exception.TooManyAttemptsException.class,
                () -> service.login("student@example.com", "wrong", "203.0.113.1"));
        assertThrows(BadCredentialsException.class,
                () -> service.login("student@example.com", "wrong", "203.0.113.2"));
    }
}
