package com.pathfinder.backend.academic.enrolment.entity;

import com.pathfinder.backend.academic.subject.entity.Subject;
import com.pathfinder.backend.student.entity.StudentProfile;
import jakarta.persistence.*;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "student_subjects",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_student_subject",
            columnNames = {"student_profile_id", "subject_id"}
        )
    }
)
public class StudentSubject {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "enrolled_at", nullable = false, updatable = false)
    private OffsetDateTime enrolledAt;

    protected StudentSubject() {
        // Required by JPA
    }

    public StudentSubject(StudentProfile studentProfile, Subject subject) {
        this.studentProfile = studentProfile;
        this.subject = subject;
        this.active = true;
    }

    @PrePersist
    protected void onCreate() {
        if (enrolledAt == null) {
            enrolledAt = OffsetDateTime.now();
        }
    }

    public UUID getId() {
        return id;
    }

    public StudentProfile getStudentProfile() {
        return studentProfile;
    }

    public Subject getSubject() {
        return subject;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public OffsetDateTime getEnrolledAt() {
        return enrolledAt;
    }
}
