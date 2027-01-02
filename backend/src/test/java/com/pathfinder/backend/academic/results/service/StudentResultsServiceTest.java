package com.pathfinder.backend.academic.results.service;

import com.pathfinder.backend.academic.examination.repository.ExaminationResultRepository;
import com.pathfinder.backend.academic.marks.repository.MonthlyMarkRepository;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentResultsServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private MonthlyMarkRepository monthlyMarkRepository;
    @Mock private ExaminationResultRepository examinationResultRepository;
    @InjectMocks private StudentResultsService studentResultsService;

    @Test
    void returnsOnlyPublishedResultsForAuthenticatedStudent() {
        UUID userId = UUID.randomUUID();
        UUID profileId = UUID.randomUUID();
        User student = new User("student@example.com", "STUDENT", "ACTIVE");
        ReflectionTestUtils.setField(student, "id", userId);
        StudentProfile profile = mock(StudentProfile.class);
        when(profile.getId()).thenReturn(profileId);
        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(student));
        when(studentProfileRepository.findByUserId(userId))
                .thenReturn(Optional.of(profile));
        when(monthlyMarkRepository
                .findAllByStudentProfileIdAndStatusOrderByCreatedAtDesc(profileId, "PUBLISHED"))
                .thenReturn(List.of());
        when(examinationResultRepository
                .findAllByStudentIdAndStatusOrderByCreatedAtDesc(userId, "PUBLISHED"))
                .thenReturn(List.of());

        var result = studentResultsService.getResultsForStudent("student@example.com");

        assertTrue(result.monthlyResults().isEmpty());
        assertTrue(result.termResults().isEmpty());
        verify(monthlyMarkRepository)
                .findAllByStudentProfileIdAndStatusOrderByCreatedAtDesc(profileId, "PUBLISHED");
        verify(examinationResultRepository)
                .findAllByStudentIdAndStatusOrderByCreatedAtDesc(userId, "PUBLISHED");
    }

    @Test
    void rejectsNonStudentAccount() {
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(new User("admin@example.com", "ADMIN", "ACTIVE")));

        assertThrows(AccessDeniedException.class,
                () -> studentResultsService.getResultsForStudent("admin@example.com"));
        verifyNoInteractions(studentProfileRepository, monthlyMarkRepository,
                examinationResultRepository);
    }

    @Test
    void deniesStudentWithoutProfile() {
        UUID userId = UUID.randomUUID();
        User student = new User("student@example.com", "STUDENT", "ACTIVE");
        ReflectionTestUtils.setField(student, "id", userId);
        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(student));
        when(studentProfileRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class,
                () -> studentResultsService.getResultsForStudent("student@example.com"));
        verifyNoInteractions(monthlyMarkRepository, examinationResultRepository);
    }
}
