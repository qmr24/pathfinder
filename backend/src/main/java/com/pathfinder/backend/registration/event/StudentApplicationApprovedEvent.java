package com.pathfinder.backend.registration.event;

import java.util.UUID;

public record StudentApplicationApprovedEvent(
        UUID studentId,
        String studentEmail
) {}
