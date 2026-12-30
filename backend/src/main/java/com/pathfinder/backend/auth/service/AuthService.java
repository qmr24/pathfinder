package com.pathfinder.backend.auth.service;

import com.pathfinder.backend.auth.dto.AuthUserResponse;
import com.pathfinder.backend.exception.TooManyAttemptsException;
import com.pathfinder.backend.security.AttemptLimiter;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Locale;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;

    private static final int MAX_LOGIN_ATTEMPTS = 5;
    // Applied only when the visitor's address is known, so one visitor cannot lock out everyone.
    private static final int MAX_ATTEMPTS_PER_ADDRESS = 50;
    private static final int MAX_ATTEMPTS_PER_ACCOUNT = 100;
    private static final Duration LOGIN_WINDOW = Duration.ofMinutes(15);

    private final AttemptLimiter attemptLimiter;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            AttemptLimiter attemptLimiter) {
        this.attemptLimiter = attemptLimiter;
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public LoginResult login(String email, String password, String clientAddress) {

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        String accountKey = "login:" + normalizedEmail;
        boolean allowed = clientAddress == null
                ? attemptLimiter.tryAcquire(accountKey, MAX_LOGIN_ATTEMPTS, LOGIN_WINDOW)
                : attemptLimiter.tryAcquire("login-address:" + clientAddress,
                                MAX_ATTEMPTS_PER_ADDRESS, LOGIN_WINDOW)
                        && attemptLimiter.tryAcquire(accountKey + "|" + clientAddress,
                                MAX_LOGIN_ATTEMPTS, LOGIN_WINDOW)
                        && attemptLimiter.tryAcquire(accountKey,
                                MAX_ATTEMPTS_PER_ACCOUNT, LOGIN_WINDOW);
        if (!allowed) {
            throw new TooManyAttemptsException(
                    "Too many sign-in attempts. Please wait 15 minutes and try again.");
        }

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        normalizedEmail,
                        password
                )
        );

        attemptLimiter.reset(accountKey);
        attemptLimiter.resetPrefix(accountKey + "|");

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated user could not be found."
                ));

        AuthUserResponse userResponse = new AuthUserResponse(
                user.getId(),
                user.getEmail(),
                user.getRole()
        );

        return new LoginResult(authentication, userResponse);
    }


    @Transactional(readOnly = true)
    public AuthUserResponse getCurrentUser(String email) {

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated user could not be found."
                ));

        return new AuthUserResponse(
                user.getId(),
                user.getEmail(),
                user.getRole()
        );
    }

    public record LoginResult(
            Authentication authentication,
            AuthUserResponse user
    ) {}
}
