package com.pathfinder.backend.auth.controller;

import java.util.Objects;
import org.springframework.beans.factory.ObjectProvider;
import com.pathfinder.backend.security.ClientAddress;
import com.pathfinder.backend.auth.dto.AuthUserResponse;
import com.pathfinder.backend.auth.dto.LoginRequest;
import com.pathfinder.backend.auth.service.AuthService;
import com.pathfinder.backend.security.SessionAccountValidator;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final ObjectProvider<ClientAddress> clientAddress;
    private final SecurityContextRepository securityContextRepository;

    private final SessionAuthenticationStrategy sessionAuthenticationStrategy =
            new ChangeSessionIdAuthenticationStrategy();

    private final SecurityContextLogoutHandler logoutHandler =
            new SecurityContextLogoutHandler();

    public AuthController(
            AuthService authService,
            SecurityContextRepository securityContextRepository,
            ObjectProvider<ClientAddress> clientAddress) {
        this.clientAddress = clientAddress;
        this.authService = authService;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/csrf")
    public CsrfResponse csrf(CsrfToken csrfToken) {
        return new CsrfResponse(
                csrfToken.getToken(),
                csrfToken.getHeaderName()
        );
    }

    @PostMapping("/login")
    public ResponseEntity<AuthUserResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        AuthService.LoginResult result = authService.login(
                request.email(),
                request.password(),
                clientAddress.stream().map(source -> source.of(httpRequest))
                        .filter(Objects::nonNull).findFirst().orElse(null)
        );

        Authentication authentication = result.authentication();

        // Protect against session fixation.
        sessionAuthenticationStrategy.onAuthentication(
                authentication,
                httpRequest,
                httpResponse
        );

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);

        // Persist authentication in the HTTP session.
        securityContextRepository.saveContext(
                context,
                httpRequest,
                httpResponse
        );

        httpRequest.getSession().setAttribute(
                SessionAccountValidator.AUTHENTICATED_AT, java.time.Instant.now());

        return ResponseEntity.ok(result.user());
    }

    @GetMapping("/me")
    public ResponseEntity<AuthUserResponse> currentUser(
            Authentication authentication) {

        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).build();
        }

        return ResponseEntity.ok(
                authService.getCurrentUser(authentication.getName())
        );
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse,
            Authentication authentication) {

        logoutHandler.logout(
                httpRequest,
                httpResponse,
                authentication
        );

        return ResponseEntity.noContent().build();
    }

    public record CsrfResponse(
            String token,
            String headerName
    ) {}
}
