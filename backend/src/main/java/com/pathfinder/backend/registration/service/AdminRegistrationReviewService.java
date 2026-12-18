package com.pathfinder.backend.registration.service;

import com.pathfinder.backend.exception.InvalidRegistrationStateException;
import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.registration.entity.RegistrationReview;
import com.pathfinder.backend.registration.event.StudentApplicationApprovedEvent;
import com.pathfinder.backend.registration.repository.RegistrationReviewRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
public class AdminRegistrationReviewService {

    private final UserRepository userRepository;
    private final RegistrationReviewRepository reviewRepository;
    private final ApplicationEventPublisher eventPublisher;

    public AdminRegistrationReviewService(
            UserRepository userRepository,
            RegistrationReviewRepository reviewRepository,
            ApplicationEventPublisher eventPublisher) {

        this.userRepository = userRepository;
        this.reviewRepository = reviewRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void reviewApplication(
            UUID studentId,
            UUID adminId,
            String decision,
            String remarks) {

        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Admin account not found."
                ));

        if (!"ADMIN".equals(admin.getRole())) {
            throw new AccessDeniedException(
                    "Only administrators can review applications."
            );
        }

        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Student application not found."
                ));

        if (!"STUDENT".equals(student.getRole())) {
            throw new InvalidRegistrationStateException(
                    "The selected account is not a student application."
            );
        }

        if (!"PENDING".equals(student.getAccountStatus())) {
            throw new InvalidRegistrationStateException(
                    "This application has already been reviewed."
            );
        }

        String normalizedDecision = decision == null
                ? ""
                : decision.trim().toUpperCase(Locale.ROOT);

        if (!normalizedDecision.equals("APPROVED")
                && !normalizedDecision.equals("REJECTED")) {
            throw new IllegalArgumentException(
                    "Decision must be APPROVED or REJECTED."
            );
        }

        student.setAccountStatus(normalizedDecision);
        userRepository.save(student);

        RegistrationReview review = new RegistrationReview(
                student,
                admin,
                normalizedDecision,
                remarks
        );

        reviewRepository.save(review);

        if ("APPROVED".equals(normalizedDecision)) {
            eventPublisher.publishEvent(
                    new StudentApplicationApprovedEvent(
                            studentId,
                            student.getEmail()
                    )
            );
        }
    }
}
