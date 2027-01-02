package com.pathfinder.backend.academic.marks.service;

import com.pathfinder.backend.academic.assessment.entity.MonthlyAssessment;
import com.pathfinder.backend.academic.assessment.repository.MonthlyAssessmentRepository;
import com.pathfinder.backend.academic.enrolment.repository.StudentSubjectRepository;
import com.pathfinder.backend.academic.marks.repository.MonthlyMarkRepository;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.student.entity.StudentProfile;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminMonthlyMarksServiceTest {
    @Mock private UserRepository userRepository;
    @Mock private MonthlyAssessmentRepository assessmentRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private StudentSubjectRepository studentSubjectRepository;
    @Mock private MonthlyMarkRepository monthlyMarkRepository;
    @Mock private com.pathfinder.backend.academic.audience.AudienceService audienceService;
    @InjectMocks private AdminMonthlyMarksService service;

    @Test
    void rejectsMarksAboveAssessmentMaximum() {
        UUID assessmentId = UUID.randomUUID();
        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        MonthlyAssessment assessment = mock(MonthlyAssessment.class);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(assessmentRepository.findById(assessmentId)).thenReturn(Optional.of(assessment));
        when(assessment.getMaxMarks()).thenReturn(100);

        assertThrows(IllegalArgumentException.class, () -> service.saveDraft(
                "admin@example.com", assessmentId, UUID.randomUUID(),
                new BigDecimal("100.01"), "A", null));
        verifyNoInteractions(studentProfileRepository, studentSubjectRepository, monthlyMarkRepository);
    }

    @Test
    void rejectsMarkForStudentNotEnrolledInSubject() {
        UUID assessmentId = UUID.randomUUID();
        UUID profileId = UUID.randomUUID();
        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        MonthlyAssessment assessment = mock(MonthlyAssessment.class);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(assessmentRepository.findById(assessmentId)).thenReturn(Optional.of(assessment));
        when(assessment.getMaxMarks()).thenReturn(100);
        StudentProfile profile = mock(StudentProfile.class);
        when(profile.getUser()).thenReturn(new User("student@example.com", "STUDENT", "ACTIVE"));
        when(studentProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));
        when(audienceService.includes(assessment, profile)).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> service.saveDraft(
                "admin@example.com", assessmentId, profileId, new BigDecimal("50"), "B", null));
        verify(monthlyMarkRepository, never()).save(any());
    }
}
