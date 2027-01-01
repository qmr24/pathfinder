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

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "exam_bookings")
public class ExamBooking {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "examination_id", nullable = false)
    private Examination examination;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private User student;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "BOOKED";

    @Column(name = "booked_at", nullable = false)
    private OffsetDateTime bookedAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected ExamBooking() {}

    public ExamBooking(Examination examination, User student) {
        this.examination = examination;
        this.student = student;
        this.bookedAt = OffsetDateTime.now();
        this.updatedAt = this.bookedAt;
    }

    public void changeStatus(String status) {
        this.status = status;
        this.updatedAt = OffsetDateTime.now();
        if ("BOOKED".equals(status)) {
            this.bookedAt = this.updatedAt;
        }
    }

    public UUID getId() { return id; }
    public Examination getExamination() { return examination; }
    public User getStudent() { return student; }
    public String getStatus() { return status; }
    public OffsetDateTime getBookedAt() { return bookedAt; }
}
