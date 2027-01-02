package com.pathfinder.backend.academic.examination.service;

import com.pathfinder.backend.academic.audience.AudienceService;
import java.util.Optional;
import com.pathfinder.backend.academic.examination.entity.Examination;
import com.pathfinder.backend.academic.examination.entity.ExaminationResult;
import com.pathfinder.backend.academic.examination.repository.ExamBookingRepository;
import com.pathfinder.backend.academic.examination.repository.ExaminationRepository;
import com.pathfinder.backend.academic.examination.repository.ExaminationResultRepository;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.Locale;

@Service
public class AdminExaminationResultService {
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ExaminationRepository examinationRepository;
    private final ExaminationResultRepository resultRepository;

    private final AudienceService audiences;
    private final ExamBookingRepository bookings;

    public record EligibleStudent(String email, String firstName, String lastName) {}

    public AdminExaminationResultService(UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            ExaminationRepository examinationRepository,
            ExaminationResultRepository resultRepository,
            AudienceService audiences,
            ExamBookingRepository bookings) {
        this.bookings = bookings;
        this.audiences = audiences;
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.examinationRepository = examinationRepository;
        this.resultRepository = resultRepository;
    }

    @Transactional(readOnly = true)
    public List<ExaminationResult> list(String adminEmail, UUID examinationId) {
        requireAdmin(adminEmail);
        requireExamination(examinationId);
        return resultRepository.findAllByExaminationId(examinationId);
    }

    @Transactional
    public ExaminationResult save(String adminEmail, UUID examinationId,
            String studentEmail, BigDecimal marks, String grade, boolean published) {
        User admin = requireAdmin(adminEmail);
        Examination exam = requireExamination(examinationId);
        if ("CANCELLED".equals(exam.getStatus())) {
            throw new IllegalArgumentException("This examination was cancelled.");
        }
        if (marks == null || marks.compareTo(BigDecimal.ZERO) < 0
                || marks.compareTo(BigDecimal.valueOf(exam.getMaxMarks())) > 0) {
            throw new IllegalArgumentException("Marks must be between 0 and the examination maximum.");
        }
        User student = userRepository.findByEmail(studentEmail.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("Student account not found."));
        if (!"STUDENT".equals(student.getRole())
                || !studentProfileRepository.existsByUserId(student.getId())) {
            throw new IllegalArgumentException("An active student account is required.");
        }
        Optional<ExaminationResult> existing = resultRepository
                .findByExaminationIdAndStudentId(examinationId, student.getId());
        // A suspended student's existing result can still be unpublished.
        if (!"ACTIVE".equals(student.getAccountStatus()) && (published || existing.isEmpty())) {
            throw new IllegalArgumentException("An active student account is required.");
        }
        // A student holding a seat can be marked even if their batch or subjects changed since.
        if (existing.isEmpty() && !audiences.includes(exam, student.getId())
                && !holdsSeat(examinationId, student.getId())) {
            throw new IllegalArgumentException("This examination is not for this student.");
        }
        ExaminationResult result = existing.orElseGet(() -> new ExaminationResult(exam, student, admin,
                        marks, normalize(grade)));
        if ("PUBLISHED".equals(result.getStatus()) && published) {
            throw new IllegalArgumentException("Unpublish this result before editing it.");
        }
        result.updateMarks(marks, normalize(grade), admin);
        if (published) result.publish(); else result.unpublish();
        return resultRepository.save(result);
    }

    /** Active students this examination is for: those a result can be entered for. */
    @Transactional(readOnly = true)
    public List<EligibleStudent> eligibleStudents(String adminEmail, UUID examinationId) {
        requireAdmin(adminEmail);
        Examination exam = requireExamination(examinationId);
        return studentProfileRepository.findAllActiveStudents().stream()
                .filter(profile -> audiences.includes(exam, profile))
                .map(profile -> new EligibleStudent(profile.getUser().getEmail(),
                        profile.getFirstName(), profile.getLastName()))
                .toList();
    }

    private boolean holdsSeat(UUID examinationId, UUID studentId) {
        return bookings.findByExaminationIdAndStudentId(examinationId, studentId)
                .filter(booking -> !"CANCELLED".equals(booking.getStatus()))
                .isPresent();
    }

    private Examination requireExamination(UUID id) {
        return examinationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found."));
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
}
