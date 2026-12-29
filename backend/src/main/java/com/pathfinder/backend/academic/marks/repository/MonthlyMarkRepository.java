package com.pathfinder.backend.academic.marks.repository;

import com.pathfinder.backend.academic.marks.entity.MonthlyMark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MonthlyMarkRepository extends JpaRepository<MonthlyMark, UUID> {

    List<MonthlyMark> findAllByStudentProfileIdAndStatusOrderByCreatedAtDesc(
        UUID studentProfileId,
        String status
    );

    List<MonthlyMark> findAllByAssessmentIdOrderByStudentProfileLastNameAsc(
        UUID assessmentId
    );

    Optional<MonthlyMark> findByStudentProfileIdAndAssessmentId(
        UUID studentProfileId,
        UUID assessmentId
    );

    boolean existsByStudentProfileIdAndAssessmentId(
        UUID studentProfileId,
        UUID assessmentId
    );

    List<MonthlyMark> findAllByAssessmentIdAndStatus(
        UUID assessmentId,
        String status
    );

    List<MonthlyMark> findAllByAssessmentId(UUID assessmentId);
}
