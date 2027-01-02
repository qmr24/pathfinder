package com.pathfinder.backend.security;

import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;

/** Decides whether a signed-in session is still backed by an unchanged, active account. */
@Service
public class SessionAccountValidator {
    public static final String AUTHENTICATED_AT = "pathfinder.authenticatedAt";

    private final UserRepository userRepository;

    public SessionAccountValidator(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public boolean isStillValid(String email, Instant authenticatedAt) {
        return userRepository.findByEmail(email)
                .filter(user -> "ACTIVE".equals(user.getAccountStatus()))
                .filter(user -> authenticatedAt != null && user.getUpdatedAt() != null
                        && !user.getUpdatedAt().toInstant().isAfter(authenticatedAt))
                .isPresent();
    }
}
