package com.pathfinder.backend.passwordreset;

public record PasswordResetRequested(String email, String rawToken) {}
