package com.pathfinder.backend.academic.assessment.entity;

import com.pathfinder.backend.academic.audience.Targeted;
import com.pathfinder.backend.academic.subject.entity.Subject;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "monthly_assessments")
public class MonthlyAssessment implements Targeted {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "assessment_year", nullable = false)
    private Short assessmentYear;

    @Column(name = "assessment_month", nullable = false)
    private Short assessmentMonth;

    @Column(name = "assessment_number", nullable = false)
    private Short assessmentNumber;

    @Column(name = "max_marks", nullable = false)
    private Integer maxMarks;

    @Column(name = "assessment_date")
    private LocalDate assessmentDate;

    @Column(name = "audience", nullable = false, length = 20)
    private String audience = Targeted.SUBJECT;

    @Column(name = "target_batch_year")
    private Short targetBatchYear;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected MonthlyAssessment() {
        // Required by JPA
    }

    public MonthlyAssessment(
        Subject subject,
        String title,
        Short assessmentYear,
        Short assessmentMonth,
        Short assessmentNumber,
        Integer maxMarks,
        LocalDate assessmentDate
    ) {
        this.subject = subject;
        this.title = title;
        this.assessmentYear = assessmentYear;
        this.assessmentMonth = assessmentMonth;
        this.assessmentNumber = assessmentNumber;
        this.maxMarks = maxMarks;
        this.assessmentDate = assessmentDate;
    }

    public UUID getId() {
        return id;
    }

    public Subject getSubject() {
        return subject;
    }

    public String getTitle() {
        return title;
    }

    public Short getAssessmentYear() {
        return assessmentYear;
    }

    public Short getAssessmentMonth() {
        return assessmentMonth;
    }

    public Short getAssessmentNumber() {
        return assessmentNumber;
    }

    public Integer getMaxMarks() {
        return maxMarks;
    }

    public LocalDate getAssessmentDate() {
        return assessmentDate;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setMaxMarks(Integer maxMarks) {
        this.maxMarks = maxMarks;
    }

    public void setAssessmentDate(LocalDate assessmentDate) {
        this.assessmentDate = assessmentDate;
    }

    @Override public String getAudience() { return audience; }
    @Override public Short getTargetBatchYear() { return targetBatchYear; }

    /** The subject of an assessment is fixed when it is created. */
    @Override public void target(String audience, Subject subject, Short batchYear) {
        this.audience = audience;
        this.targetBatchYear = batchYear;
    }
}
