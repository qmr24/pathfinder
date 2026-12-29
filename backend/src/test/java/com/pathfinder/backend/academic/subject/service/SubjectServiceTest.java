package com.pathfinder.backend.academic.subject.service;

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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubjectServiceTest {
    @Mock private SubjectRepository subjectRepository;
    @Mock private UserRepository userRepository;
    @InjectMocks private SubjectService service;

    @Test
    void studentCannotCreateSubject() {
        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(new User("student@example.com", "STUDENT", "ACTIVE")));
        assertThrows(AccessDeniedException.class,
                () -> service.createSubject("student@example.com", "acc", "Accounting", null));
        verifyNoInteractions(subjectRepository);
    }

    @Test
    void adminCreatesNormalizedSubject() {
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(new User("admin@example.com", "ADMIN", "ACTIVE")));
        when(subjectRepository.existsByCodeIgnoreCase("ACC")).thenReturn(false);
        when(subjectRepository.save(any(Subject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Subject result = service.createSubject("admin@example.com", " acc ", " Accounting ", null);

        assertEquals("ACC", result.getCode());
        assertEquals("Accounting", result.getName());
    }
}
