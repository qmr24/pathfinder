package com.pathfinder.backend.academic.examination.service;

import com.pathfinder.backend.academic.audience.AudienceService;
import com.pathfinder.backend.academic.audience.TargetRequest;
import com.pathfinder.backend.academic.examination.repository.ExaminationResultRepository;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;
import com.pathfinder.backend.academic.examination.entity.Examination;
import com.pathfinder.backend.academic.examination.repository.ExamBookingRepository;
import com.pathfinder.backend.academic.examination.repository.ExaminationRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;

@Service
public class AdminExaminationService {
    private final ExaminationRepository examinationRepository;
    private final UserRepository userRepository;
    private final ExaminationResultRepository resultRepository;
    private final ExamBookingRepository bookingRepository;

    private final AudienceService audiences;

    public AdminExaminationService(ExaminationRepository examinationRepository,
            UserRepository userRepository,
            ExaminationResultRepository resultRepository,
            ExamBookingRepository bookingRepository,
            AudienceService audiences) {
        this.audiences = audiences;
        this.bookingRepository = bookingRepository;
        this.resultRepository = resultRepository;
        this.examinationRepository = examinationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<Examination> list(String email) {
        requireAdmin(email);
        return examinationRepository.findAllByOrderByStartsAtDesc();
    }

    @Transactional
    public Examination create(String email, String title, String description,
            OffsetDateTime startsAt, OffsetDateTime endsAt, String venue,
            Integer capacity, Integer maxMarks,
            OffsetDateTime bookingOpensAt, OffsetDateTime bookingClosesAt, TargetRequest target) {
        User admin = requireAdmin(email);
        if (!endsAt.isAfter(startsAt)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
        requireValidWindow(startsAt, bookingOpensAt, bookingClosesAt);
        Examination exam = new Examination(title.trim(), description,
                startsAt, endsAt, venue.trim(), capacity, maxMarks, admin);
        exam.setBookingWindow(bookingOpensAt, bookingClosesAt);
        audiences.apply(exam, target);
        return examinationRepository.save(exam);
    }

    @Transactional
    public Examination update(String email, UUID id, String title, String description,
            OffsetDateTime startsAt, OffsetDateTime endsAt, String venue,
            Integer capacity, Integer maxMarks,
            OffsetDateTime bookingOpensAt, OffsetDateTime bookingClosesAt, TargetRequest target) {
        requireAdmin(email);
        // Locked so that no booking can slip in while the capacity changes.
        Examination exam = examinationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found."));
        if ("CANCELLED".equals(exam.getStatus()) || "COMPLETED".equals(exam.getStatus())) {
            throw new IllegalArgumentException("Cancelled or completed examinations cannot be edited.");
        }
        if (!endsAt.isAfter(startsAt)) {
            throw new IllegalArgumentException("End time must be after start time.");
        }
        BigDecimal newMaximum = BigDecimal.valueOf(maxMarks);
        if (resultRepository.findAllByExaminationId(id).stream()
                .anyMatch(result -> result.getMarksObtained().compareTo(newMaximum) > 0)) {
            throw new IllegalArgumentException("Maximum marks cannot be lower than an entered result.");
        }
        if (bookingRepository.countByExaminationIdAndStatusNot(id, "CANCELLED") > capacity) {
            throw new IllegalArgumentException("Capacity cannot be lower than the number of bookings.");
        }
        requireValidWindow(startsAt, bookingOpensAt, bookingClosesAt);
        exam.update(title.trim(), description, startsAt, endsAt, venue.trim(), capacity, maxMarks);
        exam.setBookingWindow(bookingOpensAt, bookingClosesAt);
        if (target != null && target.audience() != null) {
            audiences.apply(exam, target);
            requireNobodyExcluded(exam);
        }
        return exam;
    }

    @Transactional
    public Examination changeStatus(String email, UUID id, String status) {
        requireAdmin(email);
        Examination exam = examinationRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found."));
        Set<String> allowed = switch (exam.getStatus()) {
            case "DRAFT" -> Set.of("PUBLISHED", "CANCELLED");
            case "PUBLISHED" -> Set.of("DRAFT", "CANCELLED", "COMPLETED");
            default -> Set.of();
        };
        if (status == null || !allowed.contains(status)) {
            throw new IllegalArgumentException("That status change is not allowed.");
        }
        if ("CANCELLED".equals(status) && resultRepository.findAllByExaminationId(id).stream()
                .anyMatch(result -> "PUBLISHED".equals(result.getStatus()))) {
            throw new IllegalArgumentException("Unpublish the results before cancelling this examination.");
        }
        if ("CANCELLED".equals(status)) {
            // Keep booking rows for the audit trail, but release every reserved seat.
            // Already-recorded ATTENDED/ABSENT outcomes remain intact.
            bookingRepository.findAllByExaminationIdOrderByBookedAtAsc(id).stream()
                    .filter(booking -> "BOOKED".equals(booking.getStatus()))
                    .forEach(booking -> booking.changeStatus("CANCELLED"));
        }
        exam.changeStatus(status);
        return exam;
    }

    /** A change of audience may not strand a student who has a seat or marks. Rolls back if it would. */
    private void requireNobodyExcluded(Examination exam) {
        boolean booked = bookingRepository.findAllByExaminationIdOrderByBookedAtAsc(exam.getId()).stream()
                .filter(booking -> !"CANCELLED".equals(booking.getStatus()))
                .anyMatch(booking -> !audiences.includes(exam, booking.getStudent().getId()));
        boolean marked = resultRepository.findAllByExaminationId(exam.getId()).stream()
                .anyMatch(result -> !audiences.includes(exam, result.getStudent().getId()));
        if (booked || marked) {
            throw new IllegalArgumentException(
                    "Students with a booking or a result would no longer be included in this audience.");
        }
    }

    private static void requireValidWindow(OffsetDateTime startsAt, OffsetDateTime opensAt,
            OffsetDateTime closesAt) {
        if (opensAt != null && closesAt != null && !closesAt.isAfter(opensAt)) {
            throw new IllegalArgumentException("Booking must close after it opens.");
        }
        if (opensAt != null && !startsAt.isAfter(opensAt)) {
            throw new IllegalArgumentException("Booking must open before the examination starts.");
        }
    }

    private Examination require(UUID id) {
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
}
