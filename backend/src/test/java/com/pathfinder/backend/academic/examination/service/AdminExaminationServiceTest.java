package com.pathfinder.backend.academic.examination.service;

import com.pathfinder.backend.academic.examination.entity.Examination;
import com.pathfinder.backend.academic.examination.repository.ExaminationRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.OffsetDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminExaminationServiceTest {
    @Mock private ExaminationRepository examinationRepository;
    @Mock private UserRepository userRepository;
    @Mock private com.pathfinder.backend.academic.examination.repository.ExaminationResultRepository resultRepository;
    @Mock private com.pathfinder.backend.academic.examination.repository.ExamBookingRepository examBookingRepository;
    @Mock private com.pathfinder.backend.academic.audience.AudienceService audienceService;
    @InjectMocks private AdminExaminationService service;

    @Test
    void cancellingExaminationCancelsBookedSeatsAndPreservesRecordedAttendance() {
        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        User bookedStudent = new User("booked@example.com", "STUDENT", "ACTIVE");
        User attendedStudent = new User("attended@example.com", "STUDENT", "ACTIVE");
        ReflectionTestUtils.setField(admin, "id", java.util.UUID.randomUUID());

        Examination exam = new Examination("Term 1", null, OffsetDateTime.now().plusDays(2),
                OffsetDateTime.now().plusDays(2).plusHours(3), "School", 30, 100, admin);
        ReflectionTestUtils.setField(exam, "id", java.util.UUID.randomUUID());
        exam.changeStatus("PUBLISHED");

        com.pathfinder.backend.academic.examination.entity.ExamBooking booked =
                new com.pathfinder.backend.academic.examination.entity.ExamBooking(exam, bookedStudent);
        com.pathfinder.backend.academic.examination.entity.ExamBooking attended =
                new com.pathfinder.backend.academic.examination.entity.ExamBooking(exam, attendedStudent);
        attended.changeStatus("ATTENDED");

        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(examinationRepository.findByIdForUpdate(exam.getId())).thenReturn(Optional.of(exam));
        when(resultRepository.findAllByExaminationId(exam.getId())).thenReturn(java.util.List.of());
        when(examBookingRepository.findAllByExaminationIdOrderByBookedAtAsc(exam.getId()))
                .thenReturn(java.util.List.of(booked, attended));

        Examination cancelled = service.changeStatus("admin@example.com", exam.getId(), "CANCELLED");

        assertEquals("CANCELLED", cancelled.getStatus());
        assertEquals("CANCELLED", booked.getStatus());
        assertEquals("ATTENDED", attended.getStatus());
    }

    @Test
    void permitsCreatingHistoricalExaminations() {
        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        ReflectionTestUtils.setField(admin, "id", java.util.UUID.randomUUID());
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(examinationRepository.save(any(Examination.class))).thenAnswer(invocation -> invocation.getArgument(0));
        OffsetDateTime start = OffsetDateTime.now().minusMonths(2);

        Examination result = service.create("admin@example.com", "Term 1", null, start,
                start.plusHours(3), "School", 100, 100, null, null, null);

        assertEquals("Term 1", result.getTitle());
        assertEquals(start, result.getStartsAt());
    }
}
