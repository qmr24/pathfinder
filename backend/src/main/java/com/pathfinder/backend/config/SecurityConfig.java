package com.pathfinder.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            DatabaseUserDetailsService userDetailsService)
            throws Exception {

        http
            .userDetailsService(userDetailsService)

            .csrf(csrf -> csrf.disable())

            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            .authorizeHttpRequests(auth -> auth

                // Public student registration
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/registrations",
                    "/api/activation"
                ).permitAll()

                // Administrator endpoints
                .requestMatchers("/api/admin/**")
                .hasRole("ADMIN")

                // Student endpoints
                .requestMatchers("/api/student/**")
                .hasRole("STUDENT")

                // Other endpoints require authentication
                .anyRequest().authenticated()
            )

            .httpBasic(basic -> {});

        return http.build();
    }
}
