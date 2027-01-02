package com.pathfinder.backend.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;

/** Per-address limits for the endpoints that need no sign-in. Not a bean on purpose. */
public class PublicRequestLimitFilter extends OncePerRequestFilter {
    private static final Map<String, Integer> HOURLY_LIMITS = Map.of(
            "/api/contact", 5,
            "/api/registrations", 30,
            "/api/activation", 30,
            "/api/password-reset/request", 20,
            "/api/password-reset/confirm", 30);

    private final AttemptLimiter limiter;
    private final ClientAddress clientAddress;

    public PublicRequestLimitFilter(AttemptLimiter limiter, ClientAddress clientAddress) {
        this.limiter = limiter;
        this.clientAddress = clientAddress;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        Integer limit = "POST".equals(request.getMethod()) ? HOURLY_LIMITS.get(path) : null;
        String address = limit == null ? null : clientAddress.of(request);
        if (address != null
                && !limiter.tryAcquire("public:" + path + "|" + address, limit, Duration.ofHours(1))) {
            response.setStatus(429);
            response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"Too many requests. Please try again later.\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
