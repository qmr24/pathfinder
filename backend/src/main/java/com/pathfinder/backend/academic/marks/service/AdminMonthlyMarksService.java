package com.pathfinder.backend.academic.marks.service;

import com.pathfinder.backend.academic.assessment.entity.MonthlyAssessment;
import com.pathfinder.backend.academic.assessment.repository.MonthlyAssessmentRepository;
import com.pathfinder.backend.academic.enrolment.repository.StudentSubjectRepository;
import com.pathfinder.backend.academic.marks.entity.MonthlyMark;
import com.pathfinder.backend.academic.marks.repository.MonthlyMarkRepository;
import com.pathfinder.backend.academic.subject.entity.Subject;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class AdminMonthlyMarksService {
    private final UserRepository userRepository;
    private final MonthlyAssessmentRepository assessmentRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final StudentSubjectRepository studentSubjectRepository;
    private final MonthlyMarkRepository monthlyMarkRepository;

    public AdminMonthlyMarksService(
            UserRepository userRepository,
            MonthlyAssessmentRepository assessmentRepository,
            StudentProfileRepository studentProfileRepository,
            StudentSubjectRepository studentSubjectRepository,
            MonthlyMarkRepository monthlyMarkRepository) {
        this.userRepository = userRepository;
        this.assessmentRepository = assessmentRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.studentSubjectRepository = studentSubjectRepository;
        this.monthlyMarkRepository = monthlyMarkRepository;
    }

    @Transactional(readOnly = true)
    public List<RosterMark> getRoster(String adminEmail, UUID assessmentId) {
        requireAdmin(adminEmail);
        MonthlyAssessment assessment = findAssessment(assessmentId);
        return studentSubjectRepository
                .findAllBySubjectIdAndActiveTrue(assessment.getSubject().getId())
                .stream()
                .map(enrolment -> {
                    StudentProfile profile = enrolment.getStudentProfile();
                    MonthlyMark mark = monthlyMarkRepository
                            .findByStudentProfileIdAndAssessmentId(profile.getId(), assessmentId)
                            .orElse(null);
                    return new RosterMark(profile.getId(), profile.getFirstName(),
                            profile.getLastName(), mark == null ? null : mark.getId(),
                            mark == null ? null : mark.getMarksObtained(),
                            mark == null ? null : mark.getGrade(),
                            mark == null ? "MISSING" : mark.getStatus(),
                            mark == null ? null : mark.getRemarks());
                })
                .toList();
    }

    @Transactional
    public MonthlyMark saveDraft(
            String adminEmail,
            UUID assessmentId,
            UUID studentProfileId,
            BigDecimal marks,
            String grade,
            String remarks) {
        User admin = requireAdmin(adminEmail);
        MonthlyAssessment assessment = findAssessment(assessmentId);
        if (marks == null || marks.compareTo(BigDecimal.ZERO) < 0
                || marks.compareTo(BigDecimal.valueOf(assessment.getMaxMarks())) > 0) {
            throw new IllegalArgumentException(
                    "Marks must be between 0 and the assessment maximum.");
        }
        StudentProfile profile = studentProfileRepository.findById(studentProfileId)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
        if (!"ACTIVE".equals(profile.getUser().getAccountStatus())
                || !"STUDENT".equals(profile.getUser().getRole())) {
            throw new IllegalArgumentException("An active student account is required.");
        }
        Subject subject = assessment.getSubject();
        if (!studentSubjectRepository.existsByStudentProfileIdAndSubjectIdAndActiveTrue(
                studentProfileId, subject.getId())) {
            throw new IllegalArgumentException(
                    "The student must be actively enrolled in this subject.");
        }

        MonthlyMark mark = monthlyMarkRepository
                .findByStudentProfileIdAndAssessmentId(studentProfileId, assessmentId)
                .orElseGet(() -> new MonthlyMark(profile, assessment, marks,
                        normalize(grade), normalize(remarks), admin));
        if ("PUBLISHED".equals(mark.getStatus())) {
            throw new IllegalArgumentException("Unpublish this mark before editing it.");
        }
        mark.updateMarks(marks, normalize(grade), normalize(remarks));
        return monthlyMarkRepository.save(mark);
    }

    @Transactional
    public int setPublished(String adminEmail, UUID assessmentId, boolean published) {
        requireAdmin(adminEmail);
        MonthlyAssessment assessment = findAssessment(assessmentId);
        List<MonthlyMark> marks = monthlyMarkRepository.findAllByAssessmentId(assessmentId);
        if (published) {
            List<String> unenrolled = marks.stream()
                    .filter(mark -> !studentSubjectRepository
                            .existsByStudentProfileIdAndSubjectIdAndActiveTrue(
                                    mark.getStudentProfile().getId(), assessment.getSubject().getId()))
                    .map(mark -> mark.getStudentProfile().getFirstName() + " "
                            + mark.getStudentProfile().getLastName())
                    .toList();
            if (!unenrolled.isEmpty()) {
                throw new IllegalArgumentException(
                        "These students have marks but are no longer enrolled: "
                                + String.join(", ", unenrolled)
                                + ". Enrol them again before publishing.");
            }
        }
        for (MonthlyMark mark : marks) {
            if (published) mark.publish(); else mark.unpublish();
        }
        monthlyMarkRepository.saveAll(marks);
        return marks.size();
    }

    private MonthlyAssessment findAssessment(UUID id) {
        return assessmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Assessment not found."));
    }

    private User requireAdmin(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("Administrator account required."));
        if (!"ADMIN".equals(user.getRole())) {
            throw new AccessDeniedException("Administrator account required.");
        }
        return user;
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public record RosterMark(
            UUID studentProfileId,
            String firstName,
            String lastName,
            UUID markId,
            BigDecimal marksObtained,
            String grade,
            String status,
            String remarks) {}
}
