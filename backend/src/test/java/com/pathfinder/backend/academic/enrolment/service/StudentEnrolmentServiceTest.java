package com.pathfinder.backend.academic.enrolment.service;

import com.pathfinder.backend.academic.enrolment.entity.StudentSubject;
import com.pathfinder.backend.academic.enrolment.repository.StudentSubjectRepository;
import com.pathfinder.backend.academic.subject.entity.Subject;
import com.pathfinder.backend.academic.subject.repository.SubjectRepository;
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

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StudentEnrolmentServiceTest {
    @Mock private UserRepository userRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private StudentSubjectRepository studentSubjectRepository;
    @InjectMocks private StudentEnrolmentService service;

    @Test
    void rejectsAdminAccount() {
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(new User("admin@example.com", "ADMIN", "ACTIVE")));
        assertThrows(AccessDeniedException.class,
                () -> service.getEnrolments("admin@example.com"));
        verifyNoInteractions(studentProfileRepository, subjectRepository,
                studentSubjectRepository);
    }

    @Test
    void doesNotAllowEnrolmentInInactiveSubject() {
        UUID userId = UUID.randomUUID();
        UUID subjectId = UUID.randomUUID();
        User student = new User("student@example.com", "STUDENT", "ACTIVE");
        org.springframework.test.util.ReflectionTestUtils.setField(student, "id", userId);
        StudentProfile profile = mock(StudentProfile.class);
        Subject subject = new Subject("BIO", "Biology", null);
        subject.setActive(false);
        when(userRepository.findByEmail("student@example.com")).thenReturn(Optional.of(student));
        when(studentProfileRepository.findByUserId(userId)).thenReturn(Optional.of(profile));
        when(subjectRepository.findById(subjectId)).thenReturn(Optional.of(subject));

        assertThrows(IllegalArgumentException.class,
                () -> service.setEnrolment("student@example.com", subjectId, true));
        verify(studentSubjectRepository, never()).save(any());
    }

    @Test
    void administratorCanAssignAndReactivateExistingEnrolmentWithoutDuplicate() {
        UUID adminId = UUID.randomUUID();
        UUID profileId = UUID.randomUUID();
        UUID subjectId = UUID.randomUUID();
        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        ReflectionTestUtils.setField(admin, "id", adminId);
        User student = new User("student@example.com", "STUDENT", "ACTIVE");
        ReflectionTestUtils.setField(student, "id", UUID.randomUUID());
        StudentProfile profile = mock(StudentProfile.class);
        when(profile.getUser()).thenReturn(student);
        Subject subject = new Subject("ECON", "Economics", null);
        StudentSubject existing = new StudentSubject(profile, subject);
        existing.setActive(false);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(studentProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));
        when(subjectRepository.findById(subjectId)).thenReturn(Optional.of(subject));
        when(studentSubjectRepository.findByStudentProfileIdAndSubjectId(profileId, subjectId))
                .thenReturn(Optional.of(existing));
        when(studentSubjectRepository.save(existing)).thenReturn(existing);

        StudentSubject result = service.setAdminEnrolment("admin@example.com", profileId, subjectId, true);

        assertSame(existing, result);
        assertTrue(result.isActive());
        verify(studentSubjectRepository).save(existing);
        verify(studentSubjectRepository, times(1)).findByStudentProfileIdAndSubjectId(profileId, subjectId);
    }

    @Test
    void administratorCanAssignNewSubjectToStudent() {
        UUID profileId = UUID.randomUUID();
        UUID subjectId = UUID.randomUUID();
        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        StudentProfile profile = mock(StudentProfile.class);
        when(profile.getUser()).thenReturn(new User("student@example.com", "STUDENT", "ACTIVE"));
        Subject subject = new Subject("ACC", "Accounting", null);
        when(userRepository.findByEmail("admin@example.com")).thenReturn(Optional.of(admin));
        when(studentProfileRepository.findById(profileId)).thenReturn(Optional.of(profile));
        when(subjectRepository.findById(subjectId)).thenReturn(Optional.of(subject));
        when(studentSubjectRepository.findByStudentProfileIdAndSubjectId(profileId, subjectId))
                .thenReturn(Optional.empty());
        when(studentSubjectRepository.save(any(StudentSubject.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StudentSubject result = service.setAdminEnrolment("admin@example.com", profileId, subjectId, true);

        assertTrue(result.isActive());
        assertSame(profile, result.getStudentProfile());
        assertSame(subject, result.getSubject());
        verify(studentSubjectRepository).save(result);
    }

    @Test
    void studentCannotUseAdministratorAssignmentService() {
        when(userRepository.findByEmail("student@example.com"))
                .thenReturn(Optional.of(new User("student@example.com", "STUDENT", "ACTIVE")));

        assertThrows(AccessDeniedException.class,
                () -> service.getAdminEnrolments("student@example.com", UUID.randomUUID()));
        verifyNoInteractions(studentProfileRepository, subjectRepository, studentSubjectRepository);
    }
}
