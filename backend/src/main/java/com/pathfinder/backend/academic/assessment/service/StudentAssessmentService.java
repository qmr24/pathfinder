package com.pathfinder.backend.academic.assessment.service;

import com.pathfinder.backend.academic.assessment.entity.MonthlyAssessment;
import com.pathfinder.backend.academic.assessment.repository.MonthlyAssessmentRepository;
import com.pathfinder.backend.academic.audience.AudienceService;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** The monthly assessments a student can still expect to sit. */
@Service
public class StudentAssessmentService {
    private static final ZoneId SCHOOL_ZONE = ZoneId.of("Asia/Colombo");

    private final MonthlyAssessmentRepository assessments;
    private final UserRepository users;
    private final AudienceService audiences;

    public StudentAssessmentService(MonthlyAssessmentRepository assessments, UserRepository users,
            AudienceService audiences) {
        this.assessments = assessments;
        this.users = users;
        this.audiences = audiences;
    }

    public record UpcomingAssessment(UUID id, String title, String subjectCode, String subjectName,
            Short year, Short month, Short assessmentNumber, Integer maxMarks, LocalDate assessmentDate) {}

    @Transactional(readOnly = true)
    public List<UpcomingAssessment> upcoming(String email) {
        User student = users.findByEmail(email)
                .filter(user -> "STUDENT".equals(user.getRole()))
                .orElseThrow(() -> new AccessDeniedException("Student account required."));
        AudienceService.Scope scope = audiences.scopeOf(student.getId());
        LocalDate today = LocalDate.now(SCHOOL_ZONE);
        return assessments.findAll().stream()
                .filter(assessment -> isUpcoming(assessment, today))
                .filter(scope::includes)
                .sorted(Comparator.comparing(StudentAssessmentService::expectedOn)
                        .thenComparing(MonthlyAssessment::getTitle))
                .map(assessment -> new UpcomingAssessment(assessment.getId(), assessment.getTitle(),
                        assessment.getSubject().getCode(), assessment.getSubject().getName(),
                        assessment.getAssessmentYear(), assessment.getAssessmentMonth(),
                        assessment.getAssessmentNumber(), assessment.getMaxMarks(),
                        assessment.getAssessmentDate()))
                .toList();
    }

    /** Without a date, an assessment stays listed until its month is over. */
    static boolean isUpcoming(MonthlyAssessment assessment, LocalDate today) {
        return !expectedOn(assessment).isBefore(today);
    }

    private static LocalDate expectedOn(MonthlyAssessment assessment) {
        return assessment.getAssessmentDate() != null
                ? assessment.getAssessmentDate()
                : YearMonth.of(assessment.getAssessmentYear(), assessment.getAssessmentMonth()).atEndOfMonth();
    }
}
