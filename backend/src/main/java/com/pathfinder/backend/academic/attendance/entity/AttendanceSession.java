package com.pathfinder.backend.academic.attendance.entity;

import com.pathfinder.backend.academic.subject.entity.Subject;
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

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "attendance_sessions")
public class AttendanceSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "session_date", nullable = false)
    private LocalDate sessionDate;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    protected AttendanceSession() {}

    public AttendanceSession(Subject subject, LocalDate sessionDate, String title, User createdBy) {
        this.subject = subject;
        this.sessionDate = sessionDate;
        this.title = title;
        this.createdBy = createdBy;
        this.createdAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public Subject getSubject() { return subject; }
    public LocalDate getSessionDate() { return sessionDate; }
    public String getTitle() { return title; }
}
