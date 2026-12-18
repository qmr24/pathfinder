package com.pathfinder.backend.activation.service;

import com.pathfinder.backend.activation.entity.AccountActivationToken;
import com.pathfinder.backend.activation.repository.AccountActivationTokenRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountActivationServiceTest {

    @Mock
    private AccountActivationTokenRepository tokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private AccountActivationService activationService;

    private User student;
    private AccountActivationToken activationToken;

    private final String rawToken = "test-activation-token";
    private final String rawPassword = "SecurePassword123";

    @BeforeEach
    void setUp() {
        activationService = new AccountActivationService(
                tokenRepository,
                userRepository,
                passwordEncoder
        );

        student = new User(
                "student@example.com",
                "STUDENT",
                "APPROVED"
        );

        activationToken = new AccountActivationToken(
                student,
                hashToken(rawToken),
                OffsetDateTime.now().plusHours(24)
        );
    }

    @Test
    void shouldActivateApprovedStudentSuccessfully() {

        when(tokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(activationToken));

        when(passwordEncoder.encode(rawPassword))
                .thenReturn("bcrypt-hashed-password");

        activationService.activateAccount(rawToken, rawPassword);

        assertEquals("ACTIVE", student.getAccountStatus());
        assertEquals(
                "bcrypt-hashed-password",
                student.getPasswordHash()
        );

        assertNotEquals(rawPassword, student.getPasswordHash());

        assertNotNull(activationToken.getUsedAt());

        verify(passwordEncoder).encode(rawPassword);
        verify(userRepository).save(student);
        verify(tokenRepository).save(activationToken);
    }

    @Test
    void shouldRejectInvalidToken() {

        when(tokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> activationService.activateAccount(
                        rawToken,
                        rawPassword
                )
        );

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectExpiredToken() {

        activationToken = new AccountActivationToken(
                student,
                hashToken(rawToken),
                OffsetDateTime.now().minusHours(1)
        );

        when(tokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(activationToken));

        assertThrows(
                IllegalArgumentException.class,
                () -> activationService.activateAccount(
                        rawToken,
                        rawPassword
                )
        );

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectPreviouslyUsedToken() {

        activationToken.setUsedAt(OffsetDateTime.now());

        when(tokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(activationToken));

        assertThrows(
                IllegalArgumentException.class,
                () -> activationService.activateAccount(
                        rawToken,
                        rawPassword
                )
        );

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectRevokedToken() {

        activationToken.setRevokedAt(OffsetDateTime.now());

        when(tokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(activationToken));

        assertThrows(
                IllegalArgumentException.class,
                () -> activationService.activateAccount(
                        rawToken,
                        rawPassword
                )
        );

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectAccountThatIsNotApprovedStudent() {

        student.setAccountStatus("PENDING");

        when(tokenRepository.findByTokenHashForUpdate(anyString()))
                .thenReturn(Optional.of(activationToken));

        assertThrows(
                IllegalArgumentException.class,
                () -> activationService.activateAccount(
                        rawToken,
                        rawPassword
                )
        );

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any());
    }

    private String hashToken(String token) {
        try {
            var digest = java.security.MessageDigest.getInstance("SHA-256");

            return java.util.HexFormat.of().formatHex(
                    digest.digest(
                            token.getBytes(
                                    java.nio.charset.StandardCharsets.UTF_8
                            )
                    )
            );

        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
