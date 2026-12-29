package com.pathfinder.backend.academic.examination.controller;

import com.pathfinder.backend.academic.examination.entity.Examination;
import com.pathfinder.backend.academic.examination.service.AdminExaminationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
public class AdminExaminationController {
    private final AdminExaminationService service;

    public AdminExaminationController(AdminExaminationService service) {
        this.service = service;
    }

    @GetMapping("/api/admin/examinations")
    public List<ExaminationResponse> list(Authentication authentication) {
        return service.list(authentication.getName()).stream()
                .map(ExaminationResponse::from).toList();
    }

    @PostMapping("/api/admin/examinations")
    public ResponseEntity<ExaminationResponse> create(Authentication authentication,
            @Valid @RequestBody ExaminationRequest request) {
        Examination exam = service.create(authentication.getName(), request.title(),
                request.description(), request.startsAt(), request.endsAt(),
                request.venue(), request.capacity(), request.maxMarks());
        return ResponseEntity.status(HttpStatus.CREATED).body(ExaminationResponse.from(exam));
    }

    public record ExaminationRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 5000) String description,
            @NotNull OffsetDateTime startsAt,
            @NotNull OffsetDateTime endsAt,
            @NotBlank @Size(max = 255) String venue,
            @NotNull @Positive Integer capacity,
            @NotNull @Positive Integer maxMarks) {}

    public record ExaminationResponse(UUID id, String title, OffsetDateTime startsAt,
            Integer maxMarks, String status) {
        static ExaminationResponse from(Examination exam) {
            return new ExaminationResponse(exam.getId(), exam.getTitle(),
                    exam.getStartsAt(), exam.getMaxMarks(), exam.getStatus());
        }
    }
}
