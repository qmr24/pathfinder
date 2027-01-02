package com.pathfinder.backend.academic.examination.service;

import com.pathfinder.backend.academic.audience.AudienceService;
import com.pathfinder.backend.academic.examination.entity.ExamBooking;
import com.pathfinder.backend.academic.examination.entity.Examination;
import com.pathfinder.backend.academic.examination.repository.ExamBookingRepository;
import com.pathfinder.backend.academic.examination.repository.ExaminationRepository;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ExamBookingService {
    private static final Set<String> MARKABLE = Set.of("BOOKED", "ATTENDED", "ABSENT");

    private final ExamBookingRepository bookings;
    private final ExaminationRepository examinations;
    private final UserRepository users;
    private final StudentProfileRepository profiles;

    private final AudienceService audiences;

    public ExamBookingService(ExamBookingRepository bookings, ExaminationRepository examinations,
            UserRepository users, StudentProfileRepository profiles, AudienceService audiences) {
        this.audiences = audiences;
        this.bookings = bookings;
        this.examinations = examinations;
        this.users = users;
        this.profiles = profiles;
    }

    public record StudentExam(UUID id, String title, String description, OffsetDateTime startsAt,
            OffsetDateTime endsAt, String venue, Integer capacity, Integer maxMarks, String status,
            OffsetDateTime bookingOpensAt, OffsetDateTime bookingClosesAt, long seatsLeft,
            boolean bookingOpen, String bookingStatus,
            String subjectCode, String subjectName) {}

    /** One seat, with what an administrator needs to tell students apart. */
    public record Booking(UUID id, String studentEmail, String studentName, String status,
            OffsetDateTime bookedAt, String nic, String school, Short alExamYear) {}

    /**
     * Upcoming published examinations meant for this student, and every examination they have
     * booked (past and cancelled ones included). Drafts are never shown.
     */
    @Transactional(readOnly = true)
    public List<StudentExam> forStudent(String email) {
        User student = requireStudent(email);
        OffsetDateTime now = OffsetDateTime.now();
        AudienceService.Scope scope = audiences.scopeOf(student.getId());
        Map<UUID, ExamBooking> own = bookings.findAllByStudentId(student.getId()).stream()
                .collect(Collectors.toMap(booking -> booking.getExamination().getId(), Function.identity()));
        Map<UUID, Examination> visible = new LinkedHashMap<>();
        examinations.findAllByStatusAndEndsAtAfterOrderByStartsAtAsc("PUBLISHED", now).stream()
                .filter(scope::includes)
                .forEach(exam -> visible.put(exam.getId(), exam));
        own.values().stream()
                .map(ExamBooking::getExamination)
                .filter(exam -> !"DRAFT".equals(exam.getStatus()))
                .forEach(exam -> visible.put(exam.getId(), exam));
        return visible.values().stream()
                .sorted(Comparator.comparing(Examination::getStartsAt))
                .map(exam -> view(exam, own.get(exam.getId()), now, scope.includes(exam)))
                .toList();
    }

    @Transactional
    public StudentExam book(String email, UUID examinationId) {
        User student = requireStudent(email);
        Examination exam = examinations.findByIdForUpdate(examinationId)
                .orElseThrow(() -> new ResourceNotFoundException("Examination not found."));
        OffsetDateTime now = OffsetDateTime.now();
        // An examination for other students looks exactly like one that does not exist.
        if (!"PUBLISHED".equals(exam.getStatus()) || !audiences.includes(exam, student.getId())) {
            throw new ResourceNotFoundException("Examination not found.");
        }
        if (!bookingOpen(exam, now)) {
            throw new IllegalArgumentException("Booking is not open for this examination.");
        }
        ExamBooking booking = bookings.findByExaminationIdAndStudentId(examinationId, student.getId())
                .orElse(null);
        if (booking != null && !"CANCELLED".equals(booking.getStatus())) {
            throw new IllegalArgumentException("You have already booked this examination.");
        }
        if (taken(examinationId) >= exam.getCapacity()) {
            throw new IllegalArgumentException("This examination is fully booked.");
        }
        if (booking == null) {
            booking = new ExamBooking(exam, student);
        } else {
            booking.changeStatus("BOOKED");
        }
        bookings.saveAndFlush(booking);
        return view(exam, booking, now, true);
    }

    @Transactional
    public StudentExam cancel(String email, UUID examinationId) {
        User student = requireStudent(email);
        ExamBooking booking = bookings.findByExaminationIdAndStudentId(examinationId, student.getId())
                .filter(existing -> "BOOKED".equals(existing.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        OffsetDateTime now = OffsetDateTime.now();
        if (!booking.getExamination().getStartsAt().isAfter(now)) {
            throw new IllegalArgumentException("A booking cannot be cancelled after the examination starts.");
        }
        booking.changeStatus("CANCELLED");
        bookings.saveAndFlush(booking);
        return view(booking.getExamination(), booking, now,
                audiences.includes(booking.getExamination(), student.getId()));
    }

    @Transactional(readOnly = true)
    public List<Booking> forExamination(String adminEmail, UUID examinationId) {
        requireAdmin(adminEmail);
        if (!examinations.existsById(examinationId)) {
            throw new ResourceNotFoundException("Examination not found.");
        }
        return bookings.findAllByExaminationIdOrderByBookedAtAsc(examinationId).stream()
                .map(this::view).toList();
    }

    /** Records who sat the paper. Allowed from the start time onwards. */
    @Transactional
    public Booking mark(String adminEmail, UUID examinationId, UUID bookingId, String status) {
        requireAdmin(adminEmail);
        ExamBooking booking = bookings.findById(bookingId)
                .filter(existing -> existing.getExamination().getId().equals(examinationId))
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found."));
        Examination exam = booking.getExamination();
        if (status == null || !MARKABLE.contains(status) || "CANCELLED".equals(booking.getStatus())) {
            throw new IllegalArgumentException("That booking change is not allowed.");
        }
        if ("CANCELLED".equals(exam.getStatus()) || exam.getStartsAt().isAfter(OffsetDateTime.now())) {
            throw new IllegalArgumentException("Attendance can be recorded once the examination has started.");
        }
        booking.changeStatus(status);
        return view(booking);
    }

    private long taken(UUID examinationId) {
        return bookings.countByExaminationIdAndStatusNot(examinationId, "CANCELLED");
    }

    private static boolean bookingOpen(Examination exam, OffsetDateTime now) {
        return "PUBLISHED".equals(exam.getStatus())
                && exam.getStartsAt().isAfter(now)
                && (exam.getBookingOpensAt() == null || !exam.getBookingOpensAt().isAfter(now))
                && (exam.getBookingClosesAt() == null || exam.getBookingClosesAt().isAfter(now));
    }

    private StudentExam view(Examination exam, ExamBooking booking, OffsetDateTime now, boolean eligible) {
        return new StudentExam(exam.getId(), exam.getTitle(), exam.getDescription(), exam.getStartsAt(),
                exam.getEndsAt(), exam.getVenue(), exam.getCapacity(), exam.getMaxMarks(), exam.getStatus(),
                exam.getBookingOpensAt(), exam.getBookingClosesAt(),
                Math.max(0, exam.getCapacity() - taken(exam.getId())), eligible && bookingOpen(exam, now),
                booking == null ? null : booking.getStatus(),
                exam.getSubject() == null ? null : exam.getSubject().getCode(),
                exam.getSubject() == null ? null : exam.getSubject().getName());
    }

    private Booking view(ExamBooking booking) {
        User student = booking.getStudent();
        Optional<StudentProfile> profile = profiles.findByUserId(student.getId());
        String name = profile.map(found -> found.getFirstName() + " " + found.getLastName())
                .orElse(student.getEmail());
        return new Booking(booking.getId(), student.getEmail(), name, booking.getStatus(), booking.getBookedAt(),
                profile.map(StudentProfile::getNic).orElse(null),
                profile.map(StudentProfile::getSchool).orElse(null),
                profile.map(StudentProfile::getAlExamYear).orElse(null));
    }

    private User requireStudent(String email) {
        return users.findByEmail(email)
                .filter(user -> "STUDENT".equals(user.getRole()))
                .orElseThrow(() -> new AccessDeniedException("Student account required."));
    }

    private void requireAdmin(String email) {
        users.findByEmail(email)
                .filter(user -> "ADMIN".equals(user.getRole()))
                .orElseThrow(() -> new AccessDeniedException("Administrator account required."));
    }
}
