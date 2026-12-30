package com.pathfinder.backend.student.service;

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

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentProfileServiceTest {
    @Mock private UserRepository userRepository;
    @Mock private StudentProfileRepository profileRepository;
    @InjectMocks private StudentProfileService service;

    @Test
    void returnsOnlyTheProfileMatchedToAuthenticatedStudentEmail() {
        UUID userId = UUID.randomUUID();
        User student = new User("student@example.com", "STUDENT", "ACTIVE");
        org.springframework.test.util.ReflectionTestUtils.setField(student, "id", userId);
        StudentProfile profile = mock(StudentProfile.class);
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(profileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        assertSame(profile, service.getOwnProfile("student@example.com"));
        verify(profileRepository).findByUserId(userId);
    }

    @Test
    void rejectsAdminAndNeverLooksUpAnotherProfile() {
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(new User("admin@example.com", "ADMIN", "ACTIVE")));
        assertThrows(AccessDeniedException.class, () -> service.getOwnProfile("admin@example.com"));
        verifyNoInteractions(profileRepository);
    }
}
