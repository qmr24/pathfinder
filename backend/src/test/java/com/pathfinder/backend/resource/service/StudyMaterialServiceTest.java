package com.pathfinder.backend.resource.service;

import com.pathfinder.backend.resource.repository.StudyMaterialRepository;
import com.pathfinder.backend.resource.entity.StudyMaterial;
import com.pathfinder.backend.exception.ResourceNotFoundException;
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
class StudyMaterialServiceTest {
    @Mock private StudyMaterialRepository materialRepository;
    @Mock private UserRepository userRepository;
    @Mock private com.pathfinder.backend.academic.audience.AudienceService audienceService;
    @InjectMocks private StudyMaterialService service;

    @Test
    void requiresAdminToListManagementResources() {
        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(new User("student@example.com", "STUDENT", "ACTIVE")));
        assertThrows(AccessDeniedException.class,
                () -> service.listForAdmin("student@example.com"));
        verifyNoInteractions(materialRepository);
    }

    @Test
    void studentListingContainsOnlyPublishedResources() {
        User student = new User("student@example.com", "STUDENT", "ACTIVE");
        UUID studentId = UUID.randomUUID();
        org.springframework.test.util.ReflectionTestUtils.setField(student, "id", studentId);
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(audienceService.scopeOf(studentId)).thenReturn(
                new com.pathfinder.backend.academic.audience.AudienceService.Scope(null, java.util.Set.of()));
        when(materialRepository.findAllByPublishedTrueOrderByCreatedAtDesc())
                .thenReturn(List.of());
        assertTrue(service.listForStudent("student@example.com").isEmpty());
        verify(materialRepository).findAllByPublishedTrueOrderByCreatedAtDesc();
        verify(materialRepository, never()).findAllByOrderByCreatedAtDesc();
    }

    @Test
    void adminCanDeleteResourceMetadata() {
        UUID id = UUID.randomUUID();
        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        StudyMaterial material = mock(StudyMaterial.class);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(materialRepository.findById(id)).thenReturn(Optional.of(material));

        service.delete("admin@example.com", id);

        verify(materialRepository).delete(material);
    }

    @Test
    void adminCanEditResourceMetadata() {
        UUID id = UUID.randomUUID();
        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        StudyMaterial material = mock(StudyMaterial.class);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(materialRepository.findById(id)).thenReturn(Optional.of(material));
        when(materialRepository.save(material)).thenReturn(material);

        assertSame(material, service.update("admin@example.com", id, " New title ", " desc ",
                "notes.pdf", "https://example.com/notes.pdf", "application/pdf", 32L, "notes", null));
        verify(material).update("New title", "desc", "notes.pdf", "https://example.com/notes.pdf",
                "application/pdf", 32L, "notes");
        verify(materialRepository).save(material);
    }

    @Test
    void studentCannotDeleteResourceMetadata() {
        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(new User("student@example.com", "STUDENT", "ACTIVE")));
        assertThrows(AccessDeniedException.class, () -> service.delete("student@example.com", UUID.randomUUID()));
        verifyNoInteractions(materialRepository);
    }

    @Test
    void deletingMissingResourceReturnsNotFound() {
        UUID id = UUID.randomUUID();
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(new User("admin@example.com", "ADMIN", "ACTIVE")));
        when(materialRepository.findById(id)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.delete("admin@example.com", id));
        verify(materialRepository, never()).delete(any(StudyMaterial.class));
    }
}
