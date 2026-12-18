package com.pathfinder.backend.activation.service;

import com.pathfinder.backend.activation.entity.AccountActivationToken;
import com.pathfinder.backend.activation.repository.AccountActivationTokenRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.test.util.ReflectionTestUtils;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ActivationTokenServiceTest {

    @Mock
    private AccountActivationTokenRepository tokenRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ActivationTokenService activationTokenService;

    private UUID studentId;
    private User student;

    @BeforeEach
    void setUp() {
        studentId = UUID.randomUUID();

        student = new User(
                "student@example.com",
                "STUDENT",
                "APPROVED"
        );

        ReflectionTestUtils.setField(student, "id", studentId);
    }

    @Test
    void createTokenSuccessfullyForApprovedStudent() {

        when(userRepository.findById(studentId))
                .thenReturn(Optional.of(student));

        when(tokenRepository.save(any(AccountActivationToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ActivationTokenService.GeneratedActivationToken result =
                activationTokenService.createToken(studentId);

        assertNotNull(result);
        assertNotNull(result.rawToken());
        assertFalse(result.rawToken().isBlank());

        assertEquals(43, result.rawToken().length());

        assertTrue(
                result.expiresAt().isAfter(
                        OffsetDateTime.now(ZoneOffset.UTC)
                )
        );

        verify(tokenRepository).revokeUnusedTokens(
                eq(studentId),
                any(OffsetDateTime.class)
        );

        verify(tokenRepository).save(
                any(AccountActivationToken.class)
        );
    }

    @Test
    void createTokenRejectsPendingStudent() {

        student.setAccountStatus("PENDING");

        when(userRepository.findById(studentId))
                .thenReturn(Optional.of(student));

        assertThrows(
                IllegalStateException.class,
                () -> activationTokenService.createToken(studentId)
        );

        verify(tokenRepository, never())
                .save(any(AccountActivationToken.class));
    }

    @Test
    void createTokenRejectsNonStudentAccount() {

        student.setRole("ADMIN");

        when(userRepository.findById(studentId))
                .thenReturn(Optional.of(student));

        assertThrows(
                IllegalStateException.class,
                () -> activationTokenService.createToken(studentId)
        );

        verify(tokenRepository, never())
                .save(any(AccountActivationToken.class));
    }

    @Test
    void createTokenRejectsUnknownUser() {

        when(userRepository.findById(studentId))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> activationTokenService.createToken(studentId)
        );

        verify(tokenRepository, never())
                .save(any(AccountActivationToken.class));
    }

    @Test
    void createTokenRevokesPreviousUnusedTokens() {

        when(userRepository.findById(studentId))
                .thenReturn(Optional.of(student));

        when(tokenRepository.save(any(AccountActivationToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        activationTokenService.createToken(studentId);

        verify(tokenRepository).revokeUnusedTokens(
                eq(studentId),
                any(OffsetDateTime.class)
        );

        verify(tokenRepository).save(
                any(AccountActivationToken.class)
        );
    }
}
