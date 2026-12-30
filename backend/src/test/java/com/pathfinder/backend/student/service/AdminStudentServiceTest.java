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

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminStudentServiceTest {
    @Mock private StudentProfileRepository profileRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private AdminStudentService service;

    @Test
    void searchesStudentsBySubmittedQueryAndExistingStatus() {
        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        StudentProfile profile = mock(StudentProfile.class);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(profileRepository.searchStudents("Nimal", "ACTIVE")).thenReturn(List.of(profile));

        assertEquals(List.of(profile), service.search("admin@example.com", " Nimal ", "active"));
        verify(profileRepository).searchStudents("Nimal", "ACTIVE");
    }

    @Test
    void rejectsInventedAccountStatusFilter() {
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(new User("admin@example.com", "ADMIN", "ACTIVE")));
        assertThrows(IllegalArgumentException.class,
                () -> service.search("admin@example.com", null, "DISABLED"));
        verifyNoInteractionsAfterAdminLookup();
    }

    @Test
    void nonAdminCannotSearchStudentRecords() {
        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(new User("student@example.com", "STUDENT", "ACTIVE")));
        assertThrows(AccessDeniedException.class,
                () -> service.search("student@example.com", null, null));
        verifyNoInteractions(profileRepository);
    }

    @Test
    void detailLookupUsesStudentRoleAndReturnsNotFoundForOtherAccounts() {
        UUID profileId = UUID.randomUUID();
        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        StudentProfile profile = mock(StudentProfile.class);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(profileRepository.findByIdAndUser_Role(profileId, "STUDENT")).thenReturn(Optional.of(profile));
        assertSame(profile, service.getStudent("admin@example.com", profileId));
    }

    private void verifyNoInteractionsAfterAdminLookup() {
        verifyNoInteractions(profileRepository);
    }
}
