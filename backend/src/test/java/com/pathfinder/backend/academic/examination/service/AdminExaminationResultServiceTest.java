package com.pathfinder.backend.academic.examination.service;

import com.pathfinder.backend.academic.examination.entity.Examination;
import com.pathfinder.backend.academic.examination.entity.ExaminationResult;
import com.pathfinder.backend.academic.examination.repository.ExaminationRepository;
import com.pathfinder.backend.academic.examination.repository.ExaminationResultRepository;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminExaminationResultServiceTest {
    @Mock private UserRepository userRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private ExaminationRepository examinationRepository;
    @Mock private ExaminationResultRepository resultRepository;
    @Mock private com.pathfinder.backend.academic.audience.AudienceService audienceService;
    @Mock private com.pathfinder.backend.academic.examination.repository.ExamBookingRepository bookingRepository;
    @InjectMocks private AdminExaminationResultService service;

    @Test
    void rejectsMarksAboveExaminationMaximum() {
        UUID examinationId = UUID.randomUUID();
        Examination exam = mock(Examination.class);
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(new User("admin@example.com", "ADMIN", "ACTIVE")));
        when(examinationRepository.findById(examinationId)).thenReturn(Optional.of(exam));
        when(exam.getMaxMarks()).thenReturn(100);

        assertThrows(IllegalArgumentException.class, () -> service.save(
                "admin@example.com", examinationId, "student@example.com",
                new BigDecimal("101"), "A", true));
        verifyNoInteractions(studentProfileRepository, resultRepository);
    }

    @Test
    void createsResultWithAuthenticatedAdministratorAsEnteredBy() {
        UUID examinationId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        User student = new User("student@example.com", "STUDENT", "ACTIVE");
        ReflectionTestUtils.setField(student, "id", studentId);
        Examination exam = mock(Examination.class);

        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(examinationRepository.findById(examinationId)).thenReturn(Optional.of(exam));
        when(exam.getMaxMarks()).thenReturn(100);
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(studentProfileRepository.existsByUserId(studentId)).thenReturn(true);
        when(resultRepository.findByExaminationIdAndStudentId(examinationId, studentId))
                .thenReturn(Optional.empty());
        when(resultRepository.save(any(ExaminationResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(audienceService.includes(exam, studentId)).thenReturn(true);

        ExaminationResult result = service.save("admin@example.com", examinationId,
                "student@example.com", new BigDecimal("82.50"), "A", true);

        assertSame(admin, result.getEnteredBy());
        assertSame(student, result.getStudent());
        assertEquals(new BigDecimal("82.50"), result.getMarksObtained());
        assertEquals("PUBLISHED", result.getStatus());
        verify(resultRepository).save(result);
    }

    @Test
    void marksAStudentWhoHoldsASeatButLeftTheAudience() {
        UUID examinationId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        User student = new User("student@example.com", "STUDENT", "ACTIVE");
        ReflectionTestUtils.setField(student, "id", studentId);
        Examination exam = mock(Examination.class);
        var booking = mock(com.pathfinder.backend.academic.examination.entity.ExamBooking.class);

        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(new User("admin@example.com", "ADMIN", "ACTIVE")));
        when(examinationRepository.findById(examinationId)).thenReturn(Optional.of(exam));
        when(exam.getMaxMarks()).thenReturn(100);
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(studentProfileRepository.existsByUserId(studentId)).thenReturn(true);
        when(resultRepository.findByExaminationIdAndStudentId(examinationId, studentId))
                .thenReturn(Optional.empty());
        when(audienceService.includes(exam, studentId)).thenReturn(false);
        when(booking.getStatus()).thenReturn("BOOKED");
        when(bookingRepository.findByExaminationIdAndStudentId(examinationId, studentId))
                .thenReturn(Optional.of(booking));
        when(resultRepository.save(any(ExaminationResult.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertDoesNotThrow(() -> service.save("admin@example.com", examinationId,
                "student@example.com", new BigDecimal("40"), null, false));
    }

    @Test
    void rejectsMissingAdministrator() {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

        assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> service.save("missing@example.com", UUID.randomUUID(),
                        "student@example.com", new BigDecimal("50"), "B", false));

        verifyNoInteractions(examinationRepository, studentProfileRepository, resultRepository);
    }

    @Test
    void updatesExistingResultWithAuthenticatedAdministratorAsEnteredBy() {
        UUID examinationId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        User student = new User("student@example.com", "STUDENT", "ACTIVE");
        ReflectionTestUtils.setField(student, "id", studentId);
        Examination exam = mock(Examination.class);
        ExaminationResult existing = mock(ExaminationResult.class);

        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(examinationRepository.findById(examinationId)).thenReturn(Optional.of(exam));
        when(exam.getMaxMarks()).thenReturn(100);
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(studentProfileRepository.existsByUserId(studentId)).thenReturn(true);
        when(resultRepository.findByExaminationIdAndStudentId(examinationId, studentId))
                .thenReturn(Optional.of(existing));
        when(existing.getStatus()).thenReturn("DRAFT");
        when(resultRepository.save(existing)).thenReturn(existing);

        service.save("admin@example.com", examinationId,
                "student@example.com", new BigDecimal("68"), "B", false);

        verify(existing).updateMarks(new BigDecimal("68"), "B", admin);
        verify(resultRepository).save(existing);
    }
}
