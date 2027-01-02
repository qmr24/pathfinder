package com.pathfinder.backend.academic.audience;

import java.util.UUID;

/** The audience an administrator chose. A null audience leaves the current one unchanged. */
public record TargetRequest(String audience, UUID subjectId, Integer batchYear) {
    public static final TargetRequest UNCHANGED = new TargetRequest(null, null, null);
}
