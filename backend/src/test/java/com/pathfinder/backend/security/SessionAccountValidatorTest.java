package com.pathfinder.backend.security;

import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SessionAccountValidatorTest {

    private final UserRepository userRepository = mock(UserRepository.class);
    private final SessionAccountValidator validator = new SessionAccountValidator(userRepository);

    @Test
    void rejectsSessionWithoutAuthenticationTimestamp() {
        User user = activeUser();
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(user));

        assertFalse(validator.isStillValid("student@example.com", null));
    }

    @Test
    void rejectsSessionWhenAccountChangedAfterAuthentication() {
        User user = activeUser();
        when(user.getUpdatedAt()).thenReturn(OffsetDateTime.parse("2027-01-02T10:00:00Z"));
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(user));

        assertFalse(validator.isStillValid("student@example.com",
                Instant.parse("2027-01-02T09:59:00Z")));
    }

    @Test
    void acceptsActiveUnchangedAccount() {
        User user = activeUser();
        when(user.getUpdatedAt()).thenReturn(OffsetDateTime.parse("2027-01-02T09:00:00Z"));
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(user));

        assertTrue(validator.isStillValid("student@example.com",
                Instant.parse("2027-01-02T09:59:00Z")));
    }

    private User activeUser() {
        User user = mock(User.class);
        when(user.getAccountStatus()).thenReturn("ACTIVE");
        return user;
    }
}
