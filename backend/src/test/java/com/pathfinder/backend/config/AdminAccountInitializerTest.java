package com.pathfinder.backend.config;

import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminAccountInitializerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ApplicationArguments arguments;

    @Test
    void createsAdminWhenAccountDoesNotExist() {

        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode("secret"))
                .thenReturn("hashed-secret");

        AdminAccountInitializer initializer =
                new AdminAccountInitializer(
                        userRepository,
                        passwordEncoder,
                        " ADMIN@EXAMPLE.COM ",
                        "secret"
                );

        initializer.run(arguments);

        verify(passwordEncoder).encode("secret");

        verify(userRepository).save(argThat(user ->
                user.getEmail().equals("admin@example.com")
                        && user.getRole().equals("ADMIN")
                        && user.getAccountStatus().equals("ACTIVE")
                        && user.getPasswordHash().equals("hashed-secret")
        ));
    }

    @Test
    void existingAdminIsNotModified() {

        User existingAdmin = new User(
                "admin@example.com",
                "ADMIN",
                "ACTIVE"
        );

        existingAdmin.setPasswordHash("existing-hash");

        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(existingAdmin));

        AdminAccountInitializer initializer =
                new AdminAccountInitializer(
                        userRepository,
                        passwordEncoder,
                        "admin@example.com",
                        "new-password"
                );

        initializer.run(arguments);

        assertEquals("existing-hash", existingAdmin.getPasswordHash());

        verify(userRepository, never()).save(any(User.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void refusesToPromoteExistingStudent() {

        User student = new User(
                "admin@example.com",
                "STUDENT",
                "PENDING"
        );

        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(student));

        AdminAccountInitializer initializer =
                new AdminAccountInitializer(
                        userRepository,
                        passwordEncoder,
                        "admin@example.com",
                        "secret"
                );

        assertThrows(
                IllegalStateException.class,
                () -> initializer.run(arguments)
        );

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void skipsProvisioningWhenConfigurationIsAbsent() {

        AdminAccountInitializer initializer =
                new AdminAccountInitializer(
                        userRepository,
                        passwordEncoder,
                        "",
                        ""
                );

        assertDoesNotThrow(() -> initializer.run(arguments));

        verifyNoInteractions(userRepository, passwordEncoder);
    }

    @Test
    void rejectsIncompleteConfiguration() {

        AdminAccountInitializer initializer =
                new AdminAccountInitializer(
                        userRepository,
                        passwordEncoder,
                        "admin@example.com",
                        ""
                );

        assertThrows(
                IllegalStateException.class,
                () -> initializer.run(arguments)
        );

        verifyNoInteractions(userRepository, passwordEncoder);
    }
}
