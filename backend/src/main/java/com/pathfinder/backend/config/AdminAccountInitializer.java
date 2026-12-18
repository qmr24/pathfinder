package com.pathfinder.backend.config;

import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public AdminAccountInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${ADMIN_EMAIL:}") String adminEmail,
            @Value("${ADMIN_PASSWORD:}") String adminPassword) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {

        if (adminEmail.isBlank() && adminPassword.isBlank()) {
            return;
        }

        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            throw new IllegalStateException(
                    "Both ADMIN_EMAIL and ADMIN_PASSWORD must be configured."
            );
        }

        String normalizedEmail = adminEmail
                .trim()
                .toLowerCase(Locale.ROOT);

        User existingUser = userRepository.findByEmail(normalizedEmail)
                .orElse(null);

        if (existingUser != null) {

            if (!"ADMIN".equals(existingUser.getRole())) {
                throw new IllegalStateException(
                        "The configured administrator email belongs to a non-admin account."
                );
            }

            return;
        }

        User admin = new User(
                normalizedEmail,
                "ADMIN",
                "ACTIVE"
        );

        admin.setPasswordHash(
                passwordEncoder.encode(adminPassword)
        );

        userRepository.save(admin);
    }
}
