package com.pathfinder.backend.registration.event;

import com.pathfinder.backend.activation.service.ActivationTokenService;
import com.pathfinder.backend.email.service.ResendEmailService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentApplicationApprovedListenerTest {

    @Mock
    private ActivationTokenService activationTokenService;

    @Mock
    private ResendEmailService resendEmailService;

    private StudentApplicationApprovedListener listener;

    private final UUID studentId = UUID.randomUUID();
    private final String studentEmail = "student@example.com";

    @BeforeEach
    void setUp() {
        listener = new StudentApplicationApprovedListener(
                activationTokenService,
                resendEmailService,
                "http://localhost:3000/"
        );
    }

    @Test
    void shouldGenerateTokenAndSendActivationEmail() {
        var generatedToken =
                new ActivationTokenService.GeneratedActivationToken(
                        "test-token",
                        OffsetDateTime.now().plusHours(24)
                );

        when(activationTokenService.createToken(studentId))
                .thenReturn(generatedToken);

        var event = new StudentApplicationApprovedEvent(
                studentId,
                studentEmail
        );

        listener.handleStudentApplicationApproved(event);

        verify(activationTokenService).createToken(studentId);

        verify(resendEmailService).sendActivationEmail(
                studentEmail,
                "http://localhost:3000/activate?token=test-token"
        );
    }

    @Test
    void shouldNotSendEmailWhenTokenGenerationFails() {
        when(activationTokenService.createToken(studentId))
                .thenThrow(new IllegalStateException("Token generation failed"));

        var event = new StudentApplicationApprovedEvent(
                studentId,
                studentEmail
        );

        assertDoesNotThrow(
                () -> listener.handleStudentApplicationApproved(event)
        );

        verify(resendEmailService, never())
                .sendActivationEmail(anyString(), anyString());
    }

    @Test
    void shouldHandleEmailSendingFailureWithoutThrowing() {
        var generatedToken =
                new ActivationTokenService.GeneratedActivationToken(
                        "test-token",
                        OffsetDateTime.now().plusHours(24)
                );

        when(activationTokenService.createToken(studentId))
                .thenReturn(generatedToken);

        doThrow(new RuntimeException("Email service unavailable"))
                .when(resendEmailService)
                .sendActivationEmail(anyString(), anyString());

        var event = new StudentApplicationApprovedEvent(
                studentId,
                studentEmail
        );

        assertDoesNotThrow(
                () -> listener.handleStudentApplicationApproved(event)
        );
    }
}
