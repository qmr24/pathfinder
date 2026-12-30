package com.pathfinder.backend.activation.service;

import com.pathfinder.backend.activation.entity.AccountActivationToken;
import com.pathfinder.backend.activation.repository.AccountActivationTokenRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;

@Service
public class AccountActivationService {

    private final AccountActivationTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AccountActivationService(
            AccountActivationTokenRepository tokenRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void activateAccount(String rawToken, String rawPassword) {

        if (rawToken == null || rawToken.isBlank()
                || rawPassword == null
                || rawPassword.length() < 12
                || rawPassword.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "Invalid activation request.");
        }

        String tokenHash = hashToken(rawToken);

        AccountActivationToken activationToken =
                tokenRepository.findByTokenHashForUpdate(tokenHash)
                        .orElseThrow(() -> new IllegalArgumentException(
                                "Invalid or expired activation link."));

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        if (activationToken.getUsedAt() != null
                || activationToken.getRevokedAt() != null
                || !activationToken.getExpiresAt().isAfter(now)) {
            throw new IllegalArgumentException(
                    "Invalid or expired activation link.");
        }

        User student = activationToken.getUser();

        if (!"STUDENT".equals(student.getRole())
                || !"APPROVED".equals(student.getAccountStatus())
                || student.getPasswordHash() != null) {
            throw new IllegalArgumentException(
                    "Invalid or expired activation link.");
        }

        student.setPasswordHash(passwordEncoder.encode(rawPassword));
        student.setAccountStatus("ACTIVE");

        activationToken.setUsedAt(now);

        userRepository.save(student);
        tokenRepository.save(activationToken);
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
}
