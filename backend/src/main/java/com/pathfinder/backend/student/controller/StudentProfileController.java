package com.pathfinder.backend.student.controller;

import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.service.StudentProfileService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.UUID;

@RestController
public class StudentProfileController {
    private final StudentProfileService service;

    public StudentProfileController(StudentProfileService service) {
        this.service = service;
    }

    @GetMapping("/api/student/profile")
    public ProfileResponse getOwnProfile(Authentication authentication) {
        return ProfileResponse.from(service.getOwnProfile(authentication.getName()));
    }

    public record ProfileResponse(UUID id, String email, String firstName,
            String lastName, String phoneNumber, LocalDate dateOfBirth,
            String school, Short alExamYear) {
        static ProfileResponse from(StudentProfile profile) {
            return new ProfileResponse(profile.getId(), profile.getUser().getEmail(),
                    profile.getFirstName(), profile.getLastName(), profile.getPhoneNumber(),
                    profile.getDateOfBirth(), profile.getSchool(), profile.getAlExamYear());
        }
    }
}
