package com.pathfinder.backend.student.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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

    @PutMapping("/{profileId}")
    public StudentResponse update(Authentication authentication, @PathVariable UUID profileId,
            @Valid @RequestBody ProfileRequest request) {
        return StudentResponse.from(service.updateProfile(authentication.getName(), profileId,
                request.firstName(), request.lastName(), request.phoneNumber(),
                request.dateOfBirth(), request.address(), request.nic(), request.school(),
                request.alExamYear()));
    }

    @PutMapping("/{profileId}/status")
    public StudentResponse setStatus(Authentication authentication, @PathVariable UUID profileId,
            @Valid @RequestBody StatusRequest request) {
        return StudentResponse.from(service.setSuspended(
                authentication.getName(), profileId, request.suspended()));
    }

    public record ProfileRequest(
            @NotBlank @Size(max = 100) String firstName,
            @NotBlank @Size(max = 100) String lastName,
            @Size(max = 30) String phoneNumber,
            @Past LocalDate dateOfBirth,
            @Size(max = 1000) String address,
            @Pattern(regexp = "^$|^([0-9]{9}[VvXx]|[0-9]{12})$", message = "Enter a valid NIC number.")
            String nic,
            @Size(max = 200) String school,
            @Min(2000) @Max(2100) Short alExamYear) {}

    public record StatusRequest(@NotNull Boolean suspended) {}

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
