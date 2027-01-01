package com.pathfinder.backend.academic.attendance.repository;

import com.pathfinder.backend.academic.attendance.entity.AttendanceSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, UUID> {
    List<AttendanceSession> findAllBySubjectIdOrderBySessionDateDescTitleAsc(UUID subjectId);

    boolean existsBySubjectIdAndSessionDateAndTitle(UUID subjectId, LocalDate sessionDate, String title);
}
