package com.pathfinder.backend.academic.assessment.service;

import com.pathfinder.backend.academic.audience.AudienceService;
import com.pathfinder.backend.academic.audience.TargetRequest;
import com.pathfinder.backend.academic.audience.Targeted;
import com.pathfinder.backend.academic.marks.repository.MonthlyMarkRepository;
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
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class MonthlyAssessmentService {

    private final MonthlyAssessmentRepository assessmentRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;

    private final AudienceService audiences;
    private final MonthlyMarkRepository markRepository;

    public MonthlyAssessmentService(
            MonthlyAssessmentRepository assessmentRepository,
            SubjectRepository subjectRepository,
            UserRepository userRepository,
            AudienceService audiences,
            MonthlyMarkRepository markRepository) {
        this.audiences = audiences;
        this.markRepository = markRepository;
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
            LocalDate assessmentDate,
            TargetRequest target) {
        requireAdmin(adminEmail);
        Subject subject = subjectRepository.findById(subjectId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject not found."));
        if (!subject.isActive()) {
            throw new IllegalArgumentException("Assessments require an active subject.");
        }
        MonthlyAssessment assessment = new MonthlyAssessment(
                subject, title.trim(), year, month, number, maxMarks, assessmentDate);
        applyTarget(assessment, subjectId, target);
        requireNoOverlap(assessment, subjectId, year, month, number);
        return assessmentRepository.save(assessment);
    }

    /** Subject and period are fixed; marks already entered must stay valid. */
    @Transactional
    public MonthlyAssessment updateAssessment(String adminEmail, UUID id, String title,
            Integer maxMarks, LocalDate assessmentDate, TargetRequest target) {
        requireAdmin(adminEmail);
        MonthlyAssessment assessment = assessmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found."));
        UUID subjectId = assessment.getSubject().getId();
        applyTarget(assessment, subjectId, target);
        requireNoOverlap(assessment, subjectId, assessment.getAssessmentYear(),
                assessment.getAssessmentMonth(), assessment.getAssessmentNumber());
        BigDecimal maximum = BigDecimal.valueOf(maxMarks);
        for (var mark : markRepository.findAllByAssessmentId(id)) {
            if (mark.getMarksObtained().compareTo(maximum) > 0) {
                throw new IllegalArgumentException("Maximum marks cannot be lower than an entered mark.");
            }
            if (target != null && target.audience() != null
                    && !audiences.includes(assessment, mark.getStudentProfile())) {
                throw new IllegalArgumentException(
                        "Students with marks would no longer be included in this audience.");
            }
        }
        assessment.setTitle(title.trim());
        assessment.setMaxMarks(maxMarks);
        assessment.setAssessmentDate(assessmentDate);
        return assessment;
    }

    private void applyTarget(MonthlyAssessment assessment, UUID subjectId, TargetRequest target) {
        if (target != null && target.audience() != null) {
            audiences.apply(assessment, new TargetRequest(target.audience(), subjectId, target.batchYear()));
        }
    }

    /** One assessment per subject, period, number and batch; one without a batch covers every batch. */
    private void requireNoOverlap(Targeted assessment, UUID subjectId, Short year, Short month, Short number) {
        Short batch = assessment.getTargetBatchYear();
        boolean overlaps = assessmentRepository
                .findAllBySubjectIdAndAssessmentYearAndAssessmentMonthAndAssessmentNumber(
                        subjectId, year, month, number)
                .stream()
                .filter(other -> other != assessment)
                .anyMatch(other -> batch == null || other.getTargetBatchYear() == null
                        || batch.equals(other.getTargetBatchYear()));
        if (overlaps) {
            throw new IllegalArgumentException(
                    "An assessment already exists for this subject, period, number and batch.");
        }
    }

    private void requireAdmin(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Administrator account required."));
        if (!"ADMIN".equals(user.getRole())) {
            throw new AccessDeniedException("Administrator account required.");
        }
    }
}
