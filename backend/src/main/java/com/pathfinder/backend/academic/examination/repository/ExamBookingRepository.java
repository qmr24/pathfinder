package com.pathfinder.backend.academic.examination.repository;

import com.pathfinder.backend.academic.examination.entity.ExamBooking;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExamBookingRepository extends JpaRepository<ExamBooking, UUID> {
    Optional<ExamBooking> findByExaminationIdAndStudentId(UUID examinationId, UUID studentId);

    List<ExamBooking> findAllByStudentId(UUID studentId);

    @EntityGraph(attributePaths = "student")
    List<ExamBooking> findAllByExaminationIdOrderByBookedAtAsc(UUID examinationId);

    /** Seats taken: every booking except cancelled ones. */
    long countByExaminationIdAndStatusNot(UUID examinationId, String status);
}
