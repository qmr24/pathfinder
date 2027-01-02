package com.pathfinder.backend.academic.audience;

import com.pathfinder.backend.academic.subject.entity.Subject;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TargetedTest {
    private static final UUID ACCOUNTING = UUID.randomUUID();
    private static final UUID BUSINESS = UUID.randomUUID();

    private static Targeted item(String audience, UUID subjectId, Integer year) {
        Subject subject = null;
        if (subjectId != null) {
            subject = new Subject("S", "Subject", null);
            ReflectionTestUtils.setField(subject, "id", subjectId);
        }
        var exam = new com.pathfinder.backend.resource.entity.StudyMaterial(
                "t", null, "f", "https://example.com/f", "application/pdf", 1L, null, null);
        exam.target(audience, subject, year == null ? null : year.shortValue());
        return exam;
    }

    @Test
    void allStudentsIncludesEveryone() {
        assertTrue(item("ALL", null, null).includes(null, Set.of()));
    }

    @Test
    void batchIgnoresTheSubject() {
        Targeted batch = item("BATCH", ACCOUNTING, 2025);
        assertTrue(batch.includes((short) 2025, Set.of()));
        assertFalse(batch.includes((short) 2026, Set.of(ACCOUNTING)));
        assertFalse(batch.includes(null, Set.of(ACCOUNTING)));
    }

    @Test
    void subjectAndBatchNeedsBoth() {
        Targeted accounting2025 = item("SUBJECT_BATCH", ACCOUNTING, 2025);
        assertTrue(accounting2025.includes((short) 2025, Set.of(ACCOUNTING, BUSINESS)));
        assertFalse(accounting2025.includes((short) 2025, Set.of(BUSINESS)));
        assertFalse(accounting2025.includes((short) 2026, Set.of(ACCOUNTING)));
        assertFalse(accounting2025.includes((short) 2027, Set.of(ACCOUNTING)));
    }

    @Test
    void subjectAloneCoversEveryBatch() {
        Targeted accounting = item("SUBJECT", ACCOUNTING, null);
        assertTrue(accounting.includes(null, Set.of(ACCOUNTING)));
        assertFalse(accounting.includes((short) 2025, Set.of(BUSINESS)));
    }
}
