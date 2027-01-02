package com.pathfinder.backend.academic.examination.entity;

import com.pathfinder.backend.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "examination_results")
public class ExaminationResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examination_id", nullable = false)
    private Examination examination;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "entered_by", nullable = false)
    private User enteredBy;

    @Column(name = "marks_obtained", nullable = false, precision = 7, scale = 2)
    private BigDecimal marksObtained;

    @Column(name = "grade", length = 20)
    private String grade;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @Column(name = "published_at")
    private OffsetDateTime publishedAt;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected ExaminationResult() {}

    public ExaminationResult(Examination examination, User student, User enteredBy,
            BigDecimal marksObtained, String grade) {
        this.examination = examination;
        this.student = student;
        this.enteredBy = enteredBy;
        this.marksObtained = marksObtained;
        this.grade = grade;
        this.status = "DRAFT";
        this.createdAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public Examination getExamination() { return examination; }
    public User getStudent() { return student; }
    public User getEnteredBy() { return enteredBy; }
    public BigDecimal getMarksObtained() { return marksObtained; }
    public String getGrade() { return grade; }
    public String getStatus() { return status; }
    public OffsetDateTime getPublishedAt() { return publishedAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }

    public void updateMarks(BigDecimal marksObtained, String grade, User enteredBy) {
        this.marksObtained = marksObtained;
        this.grade = grade;
        this.enteredBy = enteredBy;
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
