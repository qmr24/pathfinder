package com.pathfinder.backend.config;

import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    public DatabaseUserDetailsService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Invalid email or password."
                ));

        boolean accountActive =
                "ACTIVE".equals(user.getAccountStatus());

        String passwordHash = user.getPasswordHash();

        boolean passwordConfigured =
                passwordHash != null && !passwordHash.isBlank();

        return org.springframework.security.core.userdetails.User
                .withUsername(user.getEmail())
                .password(passwordConfigured ? passwordHash : "")
                .roles(user.getRole())
                .disabled(!accountActive || !passwordConfigured)
                .build();
    }
}
