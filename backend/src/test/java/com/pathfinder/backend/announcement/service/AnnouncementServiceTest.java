package com.pathfinder.backend.announcement.service;

import com.pathfinder.backend.announcement.repository.AnnouncementRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AnnouncementServiceTest {
    @Mock private AnnouncementRepository announcementRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private AnnouncementService service;

    @Test
    void studentCannotListAdminAnnouncements() {
        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(new User("student@example.com", "STUDENT", "ACTIVE")));
        assertThrows(AccessDeniedException.class,
                () -> service.listForAdmin("student@example.com"));
        verifyNoInteractions(announcementRepository);
    }

    @Test
    void studentListUsesPublishedAndUnexpiredQuery() {
        when(announcementRepository.findVisibleToStudents(any())).thenReturn(List.of());
        assertTrue(service.listForStudent().isEmpty());
        verify(announcementRepository).findVisibleToStudents(any());
    }

    @Test
    void rejectsExpiryInThePast() {
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(new User("admin@example.com", "ADMIN", "ACTIVE")));
        assertThrows(IllegalArgumentException.class, () -> service.create(
                "admin@example.com", "Test", "Content", OffsetDateTime.now().minusDays(1)));
        verify(announcementRepository, never()).save(any());
    }
}
