package com.pathfinder.backend.academic.marks.entity;

import com.pathfinder.backend.academic.assessment.entity.MonthlyAssessment;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.user.entity.User;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "monthly_marks",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uq_monthly_mark_student_assessment",
            columnNames = {"student_profile_id", "assessment_id"}
        )
    }
)
public class MonthlyMark {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assessment_id", nullable = false)
    private MonthlyAssessment assessment;

    @Column(name = "marks_obtained", nullable = false, precision = 7, scale = 2)
    private BigDecimal marksObtained;

    @Column(name = "grade", length = 20)
    private String grade;

    @Column(name = "remarks")
    private String remarks;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "DRAFT";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entered_by", nullable = false)
    private User enteredBy;

    @Column(name = "published_at")
    private OffsetDateTime publishedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected MonthlyMark() {
        // Required by JPA
    }

    public MonthlyMark(
        StudentProfile studentProfile,
        MonthlyAssessment assessment,
        BigDecimal marksObtained,
        String grade,
        String remarks,
        User enteredBy
    ) {
        this.studentProfile = studentProfile;
        this.assessment = assessment;
        this.marksObtained = marksObtained;
        this.grade = grade;
        this.remarks = remarks;
        this.enteredBy = enteredBy;
        this.status = "DRAFT";
    }

    public UUID getId() {
        return id;
    }

    public StudentProfile getStudentProfile() {
        return studentProfile;
    }

    public MonthlyAssessment getAssessment() {
        return assessment;
    }

    public BigDecimal getMarksObtained() {
        return marksObtained;
    }

    public String getGrade() {
        return grade;
    }

    public String getRemarks() {
        return remarks;
    }

    public String getStatus() {
        return status;
    }

    public User getEnteredBy() {
        return enteredBy;
    }

    public OffsetDateTime getPublishedAt() {
        return publishedAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void updateMarks(BigDecimal marksObtained, String grade, String remarks) {
        this.marksObtained = marksObtained;
        this.grade = grade;
        this.remarks = remarks;
    }

    public void publish() {
        this.status = "PUBLISHED";
        this.publishedAt = OffsetDateTime.now();
    }

    public void unpublish() {
        this.status = "DRAFT";
        this.publishedAt = null;
    }
}
