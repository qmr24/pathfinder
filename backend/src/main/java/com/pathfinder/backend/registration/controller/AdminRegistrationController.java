package com.pathfinder.backend.registration.controller;

import com.pathfinder.backend.exception.ResourceNotFoundException;
import com.pathfinder.backend.registration.dto.AdminRegistrationReviewRequest;
import com.pathfinder.backend.registration.service.AdminRegistrationReviewService;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/registrations")
public class AdminRegistrationController {

    private final StudentProfileRepository studentProfileRepository;
    private final UserRepository userRepository;
    private final AdminRegistrationReviewService reviewService;

    public AdminRegistrationController(
            StudentProfileRepository studentProfileRepository,
            UserRepository userRepository,
            AdminRegistrationReviewService reviewService) {

        this.studentProfileRepository = studentProfileRepository;
        this.userRepository = userRepository;
        this.reviewService = reviewService;
    }

    @GetMapping("/pending")
    public ResponseEntity<List<PendingApplicationResponse>> getPendingApplications() {

        List<PendingApplicationResponse> applications =
                studentProfileRepository
                        .findAllByUser_AccountStatusOrderByCreatedAtAsc("PENDING")
                        .stream()
                        .map(profile -> new PendingApplicationResponse(
                                profile.getUser().getId(),
                                profile.getUser().getEmail(),
                                profile.getFirstName(),
                                profile.getLastName(),
                                profile.getPhoneNumber(),
                                profile.getDateOfBirth(),
                                profile.getAddress(),
                                profile.getNic(),
                                profile.getSchool(),
                                profile.getAlExamYear(),
                                profile.getCreatedAt()
                        ))
                        .toList();

        return ResponseEntity.ok(applications);
    }

    @PostMapping("/{studentId}/review")
    public ResponseEntity<ReviewResponse> reviewApplication(
            @PathVariable UUID studentId,
            @Valid @RequestBody AdminRegistrationReviewRequest request,
            Authentication authentication) {

        User admin = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Administrator account not found."
                ));

        reviewService.reviewApplication(
                studentId,
                admin.getId(),
                request.decision(),
                request.remarks()
        );

        return ResponseEntity.ok(
                new ReviewResponse(
                        "Application " + request.decision().toLowerCase()
                                + " successfully."
                )
        );
    }

    public record PendingApplicationResponse(
            UUID studentId,
            String email,
            String firstName,
            String lastName,
            String phoneNumber,
            LocalDate dateOfBirth,
            String address,
            String nic,
            String school,
            Short alExamYear,
            OffsetDateTime submittedAt
    ) {}

    public record ReviewResponse(String message) {}
}
