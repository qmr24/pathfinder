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
    @Mock private com.pathfinder.backend.academic.examination.repository.ExamBookingRepository examBookingRepository;
    @Mock private com.pathfinder.backend.academic.audience.AudienceService audienceService;
    @InjectMocks private AdminExaminationService service;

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
