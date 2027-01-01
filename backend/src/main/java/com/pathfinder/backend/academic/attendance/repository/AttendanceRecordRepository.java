package com.pathfinder.backend.academic.attendance.repository;

import com.pathfinder.backend.academic.attendance.entity.AttendanceRecord;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, UUID> {
    @EntityGraph(attributePaths = {"studentProfile", "studentProfile.user"})
    List<AttendanceRecord> findAllBySessionId(UUID sessionId);

    @EntityGraph(attributePaths = {"session", "session.subject"})
    List<AttendanceRecord> findAllByStudentProfileId(UUID studentProfileId);

    long countBySessionId(UUID sessionId);
}
