package com.pathfinder.backend.registration.service;

import com.pathfinder.backend.exception.InvalidRegistrationStateException;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.registration.entity.RegistrationReview;
import com.pathfinder.backend.registration.event.StudentApplicationApprovedEvent;
import com.pathfinder.backend.registration.repository.RegistrationReviewRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminRegistrationReviewServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RegistrationReviewRepository reviewRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private AdminRegistrationReviewService reviewService;

    private final UUID adminId = UUID.randomUUID();
    private final UUID studentId = UUID.randomUUID();

    @Test
    void approveStudentApplicationSuccessfully() {

        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        User student = new User("student@example.com", "STUDENT", "PENDING");

        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(userRepository.findById(studentId)).thenReturn(Optional.of(student));

        reviewService.reviewApplication(
                studentId, adminId, " approved ", "Application verified."
        );

        assertEquals("APPROVED", student.getAccountStatus());

        verify(userRepository).save(student);
        verify(reviewRepository).save(any(RegistrationReview.class));
        verify(eventPublisher).publishEvent(
                new StudentApplicationApprovedEvent(
                        studentId, "student@example.com"
                )
        );
    }

    @Test
    void rejectStudentApplicationSuccessfully() {

        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        User student = new User("student@example.com", "STUDENT", "PENDING");

        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(userRepository.findById(studentId)).thenReturn(Optional.of(student));

        reviewService.reviewApplication(
                studentId, adminId, "REJECTED", "Application rejected."
        );

        assertEquals("REJECTED", student.getAccountStatus());

        verify(userRepository).save(student);
        verify(reviewRepository).save(any(RegistrationReview.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void missingAdminThrowsResourceNotFoundException() {

        when(userRepository.findById(adminId)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> reviewService.reviewApplication(
                        studentId, adminId, "APPROVED", "Remarks"
                )
        );

        verify(userRepository, never()).save(any(User.class));
        verify(reviewRepository, never()).save(any(RegistrationReview.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void missingStudentThrowsResourceNotFoundException() {

        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");

        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(userRepository.findById(studentId)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> reviewService.reviewApplication(
                        studentId, adminId, "APPROVED", "Remarks"
                )
        );

        verify(userRepository, never()).save(any(User.class));
        verify(reviewRepository, never()).save(any(RegistrationReview.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void nonAdminCannotReviewApplication() {

        User nonAdmin = new User("user@example.com", "STUDENT", "ACTIVE");

        when(userRepository.findById(adminId)).thenReturn(Optional.of(nonAdmin));

        assertThrows(
                AccessDeniedException.class,
                () -> reviewService.reviewApplication(
                        studentId, adminId, "APPROVED", "Remarks"
                )
        );

        verify(userRepository, never()).save(any(User.class));
        verify(reviewRepository, never()).save(any(RegistrationReview.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void alreadyReviewedApplicationCannotBeReviewedAgain() {

        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        User student = new User("student@example.com", "STUDENT", "APPROVED");

        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(userRepository.findById(studentId)).thenReturn(Optional.of(student));

        assertThrows(
                InvalidRegistrationStateException.class,
                () -> reviewService.reviewApplication(
                        studentId, adminId, "REJECTED", "Second review"
                )
        );

        assertEquals("APPROVED", student.getAccountStatus());

        verify(userRepository, never()).save(any(User.class));
        verify(reviewRepository, never()).save(any(RegistrationReview.class));
        verify(eventPublisher, never()).publishEvent(any());
    }

    @Test
    void publishesApprovalEventWhenStudentIsApproved() {

        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        User student = new User("student@example.com", "STUDENT", "PENDING");

        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(userRepository.findById(studentId)).thenReturn(Optional.of(student));

        reviewService.reviewApplication(
                studentId, adminId, "APPROVED", "Verified."
        );

        verify(eventPublisher).publishEvent(
                new StudentApplicationApprovedEvent(
                        studentId, "student@example.com"
                )
        );
    }

    @Test
    void doesNotPublishApprovalEventWhenApplicationIsRejected() {

        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        User student = new User("student@example.com", "STUDENT", "PENDING");

        when(userRepository.findById(adminId)).thenReturn(Optional.of(admin));
        when(userRepository.findById(studentId)).thenReturn(Optional.of(student));

        reviewService.reviewApplication(
                studentId, adminId, "REJECTED", "Not eligible."
        );

        verify(eventPublisher, never()).publishEvent(any());
    }
}
