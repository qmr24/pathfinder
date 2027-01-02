package com.pathfinder.backend.academic.assessment.service;

import com.pathfinder.backend.academic.assessment.repository.MonthlyAssessmentRepository;
import com.pathfinder.backend.academic.subject.entity.Subject;
import com.pathfinder.backend.academic.subject.repository.SubjectRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MonthlyAssessmentServiceTest {
    @Mock private MonthlyAssessmentRepository assessmentRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private UserRepository userRepository;
    @Mock private com.pathfinder.backend.academic.audience.AudienceService audienceService;
    @Mock private com.pathfinder.backend.academic.marks.repository.MonthlyMarkRepository markRepository;
    @InjectMocks private MonthlyAssessmentService service;

    @Test
    void rejectsStudentAccount() {
        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(new User("student@example.com", "STUDENT", "ACTIVE")));
        assertThrows(AccessDeniedException.class,
                () -> service.getAssessments("student@example.com"));
        verifyNoInteractions(assessmentRepository, subjectRepository);
    }

    @Test
    void rejectsDuplicateAssessmentPeriod() {
        UUID subjectId = UUID.randomUUID();
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(new User("admin@example.com", "ADMIN", "ACTIVE")));
        Subject subject = new Subject("ACC", "Accounting", null);
        when(subjectRepository.findById(subjectId)).thenReturn(Optional.of(subject));
        when(assessmentRepository
                .findAllBySubjectIdAndAssessmentYearAndAssessmentMonthAndAssessmentNumber(
                        subjectId, (short) 2026, (short) 6, (short) 1))
                .thenReturn(java.util.List.of(new com.pathfinder.backend.academic.assessment.entity.MonthlyAssessment(
                        subject, "Earlier", (short) 2026, (short) 6, (short) 1, 100, null)));

        assertThrows(IllegalArgumentException.class, () -> service.createAssessment(
                "admin@example.com", subjectId, "Monthly test", (short) 2026,
                (short) 6, (short) 1, 100, null, null));
        verify(assessmentRepository, never()).save(any());
    }
}
