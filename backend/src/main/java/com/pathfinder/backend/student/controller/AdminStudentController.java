package com.pathfinder.backend.student.controller;

import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.service.AdminStudentService;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/students")
public class AdminStudentController {
    private final AdminStudentService service;

    public AdminStudentController(AdminStudentService service) {
        this.service = service;
    }

    @GetMapping
    public List<StudentResponse> search(Authentication authentication,
            @RequestParam(required = false) @Size(max = 100) String query,
            @RequestParam(required = false) String status) {
        return service.search(authentication.getName(), query, status).stream()
                .map(StudentResponse::from).toList();
    }

    @GetMapping("/{profileId}")
    public StudentResponse getStudent(Authentication authentication,
            @PathVariable UUID profileId) {
        return StudentResponse.from(service.getStudent(authentication.getName(), profileId));
    }

    public record StudentResponse(UUID id, String email, String firstName,
            String lastName, String phoneNumber, LocalDate dateOfBirth,
            String address, String nic, String school, Short alExamYear,
            String accountStatus, OffsetDateTime registeredAt) {
        static StudentResponse from(StudentProfile profile) {
            return new StudentResponse(profile.getId(), profile.getUser().getEmail(),
                    profile.getFirstName(), profile.getLastName(), profile.getPhoneNumber(),
                    profile.getDateOfBirth(), profile.getAddress(), profile.getNic(),
                    profile.getSchool(), profile.getAlExamYear(),
                    profile.getUser().getAccountStatus(), profile.getCreatedAt());
        }
    }
}
