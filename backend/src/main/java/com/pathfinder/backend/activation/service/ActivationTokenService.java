package com.pathfinder.backend.activation.service;

import com.pathfinder.backend.activation.entity.AccountActivationToken;
import com.pathfinder.backend.activation.repository.AccountActivationTokenRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class ActivationTokenService {

    private static final int TOKEN_BYTES = 32;
    private static final int EXPIRATION_HOURS = 24;

    private final AccountActivationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public ActivationTokenService(
            AccountActivationTokenRepository tokenRepository,
            UserRepository userRepository) {

        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
    }


    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public GeneratedActivationToken createToken(UUID studentId) {

        User student = userRepository.findById(studentId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Student not found."));

        if (!"STUDENT".equals(student.getRole())
                || !"APPROVED".equals(student.getAccountStatus())) {
            throw new IllegalStateException(
                    "Only approved students can receive activation tokens.");
        }

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        tokenRepository.revokeUnusedTokens(studentId, now);

        byte[] randomBytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(randomBytes);

        String rawToken = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(randomBytes);

        String tokenHash = hashToken(rawToken);

        OffsetDateTime expiresAt = now.plusHours(EXPIRATION_HOURS);

        AccountActivationToken activationToken =
                new AccountActivationToken(
                        student,
                        tokenHash,
                        expiresAt
                );

        tokenRepository.save(activationToken);

        return new GeneratedActivationToken(rawToken, expiresAt);
    }

    private String hashToken(String token) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is not available.", exception);
        }
    }

    public record GeneratedActivationToken(
            String rawToken,
            OffsetDateTime expiresAt
    ) {}
}
