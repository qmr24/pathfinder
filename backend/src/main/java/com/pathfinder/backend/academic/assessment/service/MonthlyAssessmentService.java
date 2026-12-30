package com.pathfinder.backend.academic.assessment.service;

import com.pathfinder.backend.academic.assessment.entity.MonthlyAssessment;
import com.pathfinder.backend.academic.assessment.repository.MonthlyAssessmentRepository;
import com.pathfinder.backend.academic.subject.entity.Subject;
import com.pathfinder.backend.academic.subject.repository.SubjectRepository;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class MonthlyAssessmentService {

    private final MonthlyAssessmentRepository assessmentRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;

    public MonthlyAssessmentService(
            MonthlyAssessmentRepository assessmentRepository,
            SubjectRepository subjectRepository,
            UserRepository userRepository) {
        this.assessmentRepository = assessmentRepository;
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<MonthlyAssessment> getAssessments(String adminEmail) {
        requireAdmin(adminEmail);
        return assessmentRepository.findAll().stream()
                .sorted(Comparator.comparing(MonthlyAssessment::getAssessmentYear).reversed()
                        .thenComparing(MonthlyAssessment::getAssessmentMonth, Comparator.reverseOrder())
                        .thenComparing(a -> a.getSubject().getName())
                        .thenComparing(MonthlyAssessment::getAssessmentNumber))
                .toList();
    }

    @Transactional
    public MonthlyAssessment createAssessment(
            String adminEmail,
            UUID subjectId,
            String title,
            Short year,
            Short month,
            Short number,
            Integer maxMarks,
            LocalDate assessmentDate) {
        requireAdmin(adminEmail);
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        if (!subject.isActive()) {
            throw new IllegalArgumentException("Assessments require an active subject.");
        }
        if (assessmentRepository
                .existsBySubjectIdAndAssessmentYearAndAssessmentMonthAndAssessmentNumber(
                        subjectId, year, month, number)) {
            throw new IllegalArgumentException(
                    "An assessment already exists for this subject and period.");
        }
        return assessmentRepository.save(new MonthlyAssessment(
                subject, title.trim(), year, month, number, maxMarks, assessmentDate));
    }

    private void requireAdmin(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Administrator account required."));
        if (!"ADMIN".equals(user.getRole())) {
            throw new AccessDeniedException("Administrator account required.");
        }
    }
}
