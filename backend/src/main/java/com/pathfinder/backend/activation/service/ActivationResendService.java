package com.pathfinder.backend.activation.service;

import com.pathfinder.backend.email.service.ResendEmailService;
import com.pathfinder.backend.exception.InvalidRegistrationStateException;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.exception.TooManyAttemptsException;
import com.pathfinder.backend.security.AttemptLimiter;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

@Service
public class ActivationResendService {
    private final StudentProfileRepository profiles;
    private final ActivationTokenService tokens;
    private final ResendEmailService emails;
    private final AttemptLimiter limiter;
    private final String frontendUrl;

    public ActivationResendService(StudentProfileRepository profiles, ActivationTokenService tokens,
            ResendEmailService emails, AttemptLimiter limiter,
            @Value("${pathfinder.frontend-url}") String frontendUrl) {
        this.profiles = profiles;
        this.tokens = tokens;
        this.emails = emails;
        this.limiter = limiter;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    public void resend(UUID profileId) {
        var account = profiles.findByIdAndUser_Role(profileId, "STUDENT")
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."))
                .getUser();
        if (!"APPROVED".equals(account.getAccountStatus()) || account.getPasswordHash() != null) {
            throw new InvalidRegistrationStateException(
                    "Only approved students who have not activated can receive this email.");
        }
        if (!limiter.tryAcquire("activation:" + account.getId(), 3, Duration.ofHours(1))) {
            throw new TooManyAttemptsException("Too many activation emails. Please try again later.");
        }
        var token = tokens.createToken(account.getId());
        emails.sendActivationEmail(account.getEmail(),
                frontendUrl + "/activate?token=" + token.rawToken());
    }
}
