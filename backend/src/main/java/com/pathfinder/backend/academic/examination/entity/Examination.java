package com.pathfinder.backend.academic.examination.entity;

import com.pathfinder.backend.academic.audience.Targeted;
import com.pathfinder.backend.academic.subject.entity.Subject;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import com.pathfinder.backend.user.entity.User;
import java.time.OffsetDateTime;

import java.util.UUID;

@Entity
@Table(name = "examinations")
public class Examination implements Targeted {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "max_marks", nullable = false)
    private Integer maxMarks;

    @Column(name = "description")
    private String description;

    @Column(name = "starts_at", nullable = false)
    private OffsetDateTime startsAt;

    @Column(name = "ends_at", nullable = false)
    private OffsetDateTime endsAt;

    @Column(name = "venue", nullable = false, length = 255)
    private String venue;

    @Column(name = "capacity", nullable = false)
    private Integer capacity;

    @Column(name = "booking_opens_at")
    private OffsetDateTime bookingOpensAt;

    @Column(name = "booking_closes_at")
    private OffsetDateTime bookingClosesAt;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "DRAFT";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id")
    private Subject subject;

    @Column(name = "audience", nullable = false, length = 20)
    private String audience = Targeted.ALL;

    @Column(name = "target_batch_year")
    private Short targetBatchYear;

    protected Examination() {}

    public Examination(String title, String description, OffsetDateTime startsAt,
            OffsetDateTime endsAt, String venue, Integer capacity,
            Integer maxMarks, User createdBy) {
        this.title = title;
        this.description = description;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.venue = venue;
        this.capacity = capacity;
        this.maxMarks = maxMarks;
        this.createdBy = createdBy;
        this.status = "DRAFT";
        this.createdAt = OffsetDateTime.now();
        this.updatedAt = this.createdAt;
    }

    public void update(String title, String description, OffsetDateTime startsAt,
            OffsetDateTime endsAt, String venue, Integer capacity, Integer maxMarks) {
        this.title = title;
        this.description = description;
        this.startsAt = startsAt;
        this.endsAt = endsAt;
        this.venue = venue;
        this.capacity = capacity;
        this.maxMarks = maxMarks;
        this.updatedAt = OffsetDateTime.now();
    }

    public void setBookingWindow(OffsetDateTime opensAt, OffsetDateTime closesAt) {
        this.bookingOpensAt = opensAt;
        this.bookingClosesAt = closesAt;
    }

    public void changeStatus(String status) {
        this.status = status;
        this.updatedAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public OffsetDateTime getBookingOpensAt() { return bookingOpensAt; }
    public OffsetDateTime getBookingClosesAt() { return bookingClosesAt; }
    public String getDescription() { return description; }
    public OffsetDateTime getEndsAt() { return endsAt; }
    public String getVenue() { return venue; }
    public Integer getCapacity() { return capacity; }
    public String getTitle() { return title; }
    public Integer getMaxMarks() { return maxMarks; }
    public String getStatus() { return status; }
    public OffsetDateTime getStartsAt() { return startsAt; }

    @Override public String getAudience() { return audience; }
    @Override public Short getTargetBatchYear() { return targetBatchYear; }
    @Override public Subject getSubject() { return subject; }
    @Override public void target(String audience, Subject subject, Short batchYear) {
        this.audience = audience;
        this.subject = subject;
        this.targetBatchYear = batchYear;
    }
}
