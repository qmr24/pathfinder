package com.pathfinder.backend.registration.service;

import com.pathfinder.backend.exception.EmailAlreadyRegisteredException;
import com.pathfinder.backend.exception.NicAlreadyRegisteredException;
import com.pathfinder.backend.registration.dto.StudentRegistrationRequest;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.springframework.test.util.ReflectionTestUtils;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private StudentProfileRepository studentProfileRepository;

    @InjectMocks
    private RegistrationService registrationService;

    private StudentRegistrationRequest request;

    @BeforeEach
    void setUp() {
        request = new StudentRegistrationRequest(
                "  STUDENT@EXAMPLE.COM  ",
                "John",
                "Smith",
                "0771234567",
                LocalDate.of(2005, 5, 10),
                "Colombo",
                "200512345V",
                "D.S. Senanayake College",
                2026
        );
    }

    @Test
    void registerStudentSuccessfully() {
        UUID expectedId = UUID.randomUUID();

        when(userRepository.existsByEmail("student@example.com"))
                .thenReturn(false);
        when(studentProfileRepository.existsByNicIgnoreCase("200512345V"))
                .thenReturn(false);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    ReflectionTestUtils.setField(user, "id", expectedId);
                    return user;
                });

        UUID result = registrationService.registerStudent(request);

        assertEquals(expectedId, result);

        ArgumentCaptor<User> userCaptor =
                ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertEquals("student@example.com", savedUser.getEmail());
        assertEquals("STUDENT", savedUser.getRole());
        assertEquals("PENDING", savedUser.getAccountStatus());

        ArgumentCaptor<StudentProfile> profileCaptor =
                ArgumentCaptor.forClass(StudentProfile.class);
        verify(studentProfileRepository).save(profileCaptor.capture());

        StudentProfile savedProfile = profileCaptor.getValue();
        assertEquals("200512345V", savedProfile.getNic());
        assertEquals("D.S. Senanayake College", savedProfile.getSchool());
        assertEquals(Short.valueOf((short) 2026), savedProfile.getAlExamYear());
    }

    @Test
    void registerStudentWithExistingEmailThrowsException() {
        when(userRepository.existsByEmail("student@example.com"))
                .thenReturn(true);

        assertThrows(
                EmailAlreadyRegisteredException.class,
                () -> registrationService.registerStudent(request)
        );

        verify(userRepository, never()).save(any(User.class));
        verify(studentProfileRepository, never()).save(any(StudentProfile.class));
    }

    @Test
    void registerStudentWithExistingNicThrowsException() {
        when(userRepository.existsByEmail("student@example.com"))
                .thenReturn(false);
        when(studentProfileRepository.existsByNicIgnoreCase("200512345V"))
                .thenReturn(true);

        assertThrows(
                NicAlreadyRegisteredException.class,
                () -> registrationService.registerStudent(request)
        );

        verify(userRepository, never()).save(any(User.class));
        verify(studentProfileRepository, never()).save(any(StudentProfile.class));
    }

    @Test
    void registerStudentNormalisesEmail() {
        when(userRepository.existsByEmail("student@example.com"))
                .thenReturn(false);
        when(studentProfileRepository.existsByNicIgnoreCase("200512345V"))
                .thenReturn(false);

        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> {
                    User user = invocation.getArgument(0);
                    ReflectionTestUtils.setField(
                            user, "id", UUID.randomUUID()
                    );
                    return user;
                });

        registrationService.registerStudent(request);

        verify(userRepository).existsByEmail("student@example.com");
    }
}
