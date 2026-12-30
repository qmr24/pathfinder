package com.pathfinder.backend.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * The visitor's address as reported by the frontend proxy. It is trusted only when the request
 * carries the shared secret, because anyone who can reach the backend can send headers.
 */
@Component
public class ClientAddress {
    private final byte[] secret;

    public ClientAddress(@Value("${pathfinder.proxy-shared-secret:}") String secret) {
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
    }

    /** Returns null when the address is unknown or cannot be trusted. */
    public String of(HttpServletRequest request) {
        String supplied = request.getHeader("X-Proxy-Secret");
        if (secret.length == 0 || supplied == null
                || !MessageDigest.isEqual(secret, supplied.getBytes(StandardCharsets.UTF_8))) {
            return null;
        }
        String address = request.getHeader("X-Client-IP");
        return address == null || address.isBlank() || address.length() > 64 ? null : address.trim();
    }
}
