package com.pathfinder.backend.academic.audience;

import com.pathfinder.backend.academic.enrolment.repository.StudentSubjectRepository;
import com.pathfinder.backend.academic.subject.entity.Subject;
import com.pathfinder.backend.academic.subject.repository.SubjectRepository;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** The one place that decides which students something is for. */
@Service
public class AudienceService {
    private static final Set<String> AUDIENCES = Set.of(
            Targeted.ALL, Targeted.BATCH, Targeted.SUBJECT_BATCH, Targeted.SUBJECT);

    private final SubjectRepository subjects;
    private final StudentProfileRepository profiles;
    private final StudentSubjectRepository enrolments;

    public AudienceService(SubjectRepository subjects, StudentProfileRepository profiles,
            StudentSubjectRepository enrolments) {
        this.subjects = subjects;
        this.profiles = profiles;
        this.enrolments = enrolments;
    }

    /** A student's batch and active subjects. */
    public record Scope(Short batchYear, Set<UUID> subjectIds) {
        public boolean includes(Targeted item) {
            return item.includes(batchYear, subjectIds);
        }
    }

    /** A user without a student profile only receives what is for all students. */
    public Scope scopeOf(UUID userId) {
        return profiles.findByUserId(userId).map(this::scopeFor)
                .orElseGet(() -> new Scope(null, Set.of()));
    }

    private Scope scopeFor(StudentProfile profile) {
        return new Scope(profile.getAlExamYear(),
                enrolments.findAllByStudentProfileIdAndActiveTrue(profile.getId()).stream()
                        .map(enrolment -> enrolment.getSubject().getId())
                        .collect(Collectors.toSet()));
    }

    public boolean includes(Targeted item, UUID userId) {
        return Targeted.ALL.equals(item.getAudience()) || scopeOf(userId).includes(item);
    }

    public boolean includes(Targeted item, StudentProfile profile) {
        return Targeted.ALL.equals(item.getAudience()) || scopeFor(profile).includes(item);
    }

    /** Validates the administrator's choice and records it on the item. */
    public void apply(Targeted item, TargetRequest request) {
        if (request == null || request.audience() == null) {
            return;
        }
        String audience = request.audience();
        if (!AUDIENCES.contains(audience)) {
            throw new IllegalArgumentException("Choose who this is for.");
        }
        boolean needsBatch = Targeted.BATCH.equals(audience) || Targeted.SUBJECT_BATCH.equals(audience);
        boolean needsSubject = Targeted.SUBJECT.equals(audience) || Targeted.SUBJECT_BATCH.equals(audience);
        Integer year = request.batchYear();
        if (needsBatch && (year == null || year < 2000 || year > 2100)) {
            throw new IllegalArgumentException("Choose the batch (A/L examination year) this is for.");
        }
        if (needsSubject && request.subjectId() == null) {
            throw new IllegalArgumentException("Choose the subject this is for.");
        }
        Subject subject = null;
        if (request.subjectId() != null) {
            subject = subjects.findById(request.subjectId())
                    .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
            boolean unchanged = item.getSubject() != null && item.getSubject().getId().equals(subject.getId());
            if (!unchanged && !subject.isActive()) {
                throw new IllegalArgumentException("Choose an active subject.");
            }
        }
        item.target(audience, needsSubject ? subject : null, needsBatch ? year.shortValue() : null);
    }
}
