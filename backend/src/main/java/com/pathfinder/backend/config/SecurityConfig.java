package com.pathfinder.backend.config;

import jakarta.servlet.DispatcherType;
import com.pathfinder.backend.security.PublicRequestLimitFilter;
import com.pathfinder.backend.security.ClientAddress;
import com.pathfinder.backend.security.AttemptLimiter;
import com.pathfinder.backend.security.ActiveAccountFilter;
import com.pathfinder.backend.security.SessionAccountValidator;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.HttpSessionCsrfTokenRepository;

@Configuration
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            DatabaseUserDetailsService userDetailsService,
            SecurityContextRepository securityContextRepository,
            ObjectProvider<SessionAccountValidator> sessionAccountValidator,
            ObjectProvider<AttemptLimiter> attemptLimiter,
            ObjectProvider<ClientAddress> clientAddress)
            throws Exception {

        sessionAccountValidator.ifAvailable(validator -> http.addFilterBefore(
                new ActiveAccountFilter(validator), AuthorizationFilter.class));

        AttemptLimiter limiter = attemptLimiter.getIfAvailable();
        ClientAddress address = clientAddress.getIfAvailable();
        if (limiter != null && address != null) {
            http.addFilterBefore(new PublicRequestLimitFilter(limiter, address),
                    AuthorizationFilter.class);
        }

        http
            .userDetailsService(userDetailsService)

            .securityContext(context -> context
                .securityContextRepository(securityContextRepository)
            )

            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
            )

            .csrf(csrf -> csrf
                .csrfTokenRepository(new HttpSessionCsrfTokenRepository())
            )

            .authorizeHttpRequests(auth -> auth
                // Lets error responses through instead of turning them into an empty 401.
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/auth/login",
                    "/api/contact",
                    "/api/registrations",
                    "/api/activation",
                    "/api/password-reset/request",
                    "/api/password-reset/confirm"
                ).permitAll()
                .requestMatchers("/actuator/health/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/student/**").hasRole("STUDENT")
                .anyRequest().authenticated()
            )

            .exceptionHandling(exception -> exception
                .authenticationEntryPoint(
                    new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)
                )
            )

            .httpBasic(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable);

        return http.build();
    }
}
