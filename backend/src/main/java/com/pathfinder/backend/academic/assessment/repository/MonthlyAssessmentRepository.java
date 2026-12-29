package com.pathfinder.backend.academic.assessment.repository;

import com.pathfinder.backend.academic.assessment.entity.MonthlyAssessment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MonthlyAssessmentRepository extends JpaRepository<MonthlyAssessment, UUID> {

    List<MonthlyAssessment> findAllBySubjectIdOrderByAssessmentYearDescAssessmentMonthDescAssessmentNumberAsc(
        UUID subjectId
    );

    List<MonthlyAssessment> findAllByAssessmentYearAndAssessmentMonthOrderByAssessmentNumberAsc(
        Short assessmentYear,
        Short assessmentMonth
    );

    Optional<MonthlyAssessment> findBySubjectIdAndAssessmentYearAndAssessmentMonthAndAssessmentNumber(
        UUID subjectId,
        Short assessmentYear,
        Short assessmentMonth,
        Short assessmentNumber
    );

    boolean existsBySubjectIdAndAssessmentYearAndAssessmentMonthAndAssessmentNumber(
        UUID subjectId,
        Short assessmentYear,
        Short assessmentMonth,
        Short assessmentNumber
    );
}
