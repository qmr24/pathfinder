package com.pathfinder.backend.academic.audience;

import com.pathfinder.backend.academic.subject.entity.Subject;

import java.util.Set;
import java.util.UUID;

/** Something that is published to some or all students. */
public interface Targeted {
    String ALL = "ALL";
    String BATCH = "BATCH";
    String SUBJECT_BATCH = "SUBJECT_BATCH";
    /** Everyone studying the subject, whatever their batch. */
    String SUBJECT = "SUBJECT";

    String getAudience();

    Short getTargetBatchYear();

    Subject getSubject();

    void target(String audience, Subject subject, Short batchYear);

    /** Whether a student of this batch, studying these subjects, is part of the audience. */
    default boolean includes(Short studentBatch, Set<UUID> studentSubjects) {
        boolean batch = studentBatch != null && studentBatch.equals(getTargetBatchYear());
        boolean subject = getSubject() != null && studentSubjects.contains(getSubject().getId());
        return switch (getAudience()) {
            case ALL -> true;
            case BATCH -> batch;
            case SUBJECT_BATCH -> batch && subject;
            case SUBJECT -> subject;
            default -> false;
        };
    }
}
