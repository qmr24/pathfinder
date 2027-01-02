package com.pathfinder.backend.passwordreset;

import com.pathfinder.backend.activation.entity.AccountActivationToken;
import com.pathfinder.backend.activation.repository.AccountActivationTokenRepository;
import com.pathfinder.backend.security.AttemptLimiter;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

/**
 * Reuses the activation token table. Activation requires an APPROVED account without a password,
 * and reset requires an ACTIVE account with one, so a token cannot serve both purposes.
 */
@Service
public class PasswordResetService {
    /** Short enough that a leaked email is soon useless. */
    static final Duration LINK_LIFETIME = Duration.ofMinutes(30);
    private static final String INVALID = "Invalid or expired password reset link.";

    private final UserRepository userRepository;
    private final AccountActivationTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AttemptLimiter attemptLimiter;
    private final ApplicationEventPublisher events;
    private final SecureRandom random = new SecureRandom();

    public PasswordResetService(UserRepository userRepository,
            AccountActivationTokenRepository tokenRepository, PasswordEncoder passwordEncoder,
            AttemptLimiter attemptLimiter, ApplicationEventPublisher events) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.attemptLimiter = attemptLimiter;
        this.events = events;
    }

    /** Silent for unknown, inactive or rate-limited addresses, so accounts cannot be probed. */
    @Transactional
    public void requestReset(String email) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (!attemptLimiter.tryAcquire("reset:" + normalized, 3, Duration.ofHours(1))) {
            return;
        }
        userRepository.findByEmail(normalized).filter(this::canReset).ifPresent(user -> {
            OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
            tokenRepository.revokeUnusedTokens(user.getId(), now);
            byte[] bytes = new byte[32];
            random.nextBytes(bytes);
            String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            tokenRepository.save(new AccountActivationToken(user, hash(raw), now.plus(LINK_LIFETIME)));
            events.publishEvent(new PasswordResetRequested(user.getEmail(), raw));
        });
    }

    @Transactional
    public void resetPassword(String rawToken, String password) {
        if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Use a password of 12 to 72 characters.");
        }
        AccountActivationToken token = tokenRepository.findByTokenHashForUpdate(hash(rawToken))
                .orElseThrow(() -> new IllegalArgumentException(INVALID));
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        User user = token.getUser();
        if (token.getUsedAt() != null || token.getRevokedAt() != null
                || !token.getExpiresAt().isAfter(now) || !canReset(user)) {
            throw new IllegalArgumentException(INVALID);
        }
        user.setPasswordHash(passwordEncoder.encode(password));
        token.setUsedAt(now);
        attemptLimiter.reset("login:" + user.getEmail());
        attemptLimiter.resetPrefix("login:" + user.getEmail() + "|");
    }

    private boolean canReset(User user) {
        return "ACTIVE".equals(user.getAccountStatus()) && user.getPasswordHash() != null;
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }
}
