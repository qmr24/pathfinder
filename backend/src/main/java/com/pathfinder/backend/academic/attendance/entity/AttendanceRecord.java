package com.pathfinder.backend.academic.attendance.entity;

import com.pathfinder.backend.student.entity.StudentProfile;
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
@Table(name = "attendance_records")
public class AttendanceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false)
    private AttendanceSession session;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_profile_id", nullable = false)
    private StudentProfile studentProfile;

    @Column(name = "status", nullable = false, length = 20)
    private String status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "marked_by", nullable = false)
    private User markedBy;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected AttendanceRecord() {}

    public AttendanceRecord(AttendanceSession session, StudentProfile studentProfile) {
        this.session = session;
        this.studentProfile = studentProfile;
    }

    public void mark(String status, User markedBy) {
        this.status = status;
        this.markedBy = markedBy;
        this.updatedAt = OffsetDateTime.now();
    }

    public AttendanceSession getSession() { return session; }
    public StudentProfile getStudentProfile() { return studentProfile; }
    public String getStatus() { return status; }
}
