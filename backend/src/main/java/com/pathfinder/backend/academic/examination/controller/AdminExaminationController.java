package com.pathfinder.backend.academic.examination.controller;

import com.pathfinder.backend.academic.audience.TargetRequest;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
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
                request.venue(), request.capacity(), request.maxMarks(),
                request.bookingOpensAt(), request.bookingClosesAt(), request.target());
        return ResponseEntity.status(HttpStatus.CREATED).body(ExaminationResponse.from(exam));
    }

    @PutMapping("/api/admin/examinations/{examinationId}")
    public ExaminationResponse update(Authentication authentication,
            @PathVariable UUID examinationId, @Valid @RequestBody ExaminationRequest request) {
        return ExaminationResponse.from(service.update(authentication.getName(), examinationId,
                request.title(), request.description(), request.startsAt(), request.endsAt(),
                request.venue(), request.capacity(), request.maxMarks(),
                request.bookingOpensAt(), request.bookingClosesAt(), request.target()));
    }

    @PutMapping("/api/admin/examinations/{examinationId}/status")
    public ExaminationResponse changeStatus(Authentication authentication,
            @PathVariable UUID examinationId, @RequestBody StatusRequest request) {
        return ExaminationResponse.from(service.changeStatus(
                authentication.getName(), examinationId, request.status()));
    }

    public record StatusRequest(String status) {}

    public record ExaminationRequest(
            @NotBlank @Size(max = 200) String title,
            @Size(max = 5000) String description,
            @NotNull OffsetDateTime startsAt,
            @NotNull OffsetDateTime endsAt,
            @NotBlank @Size(max = 255) String venue,
            @NotNull @Positive Integer capacity,
            @NotNull @Positive Integer maxMarks,
            OffsetDateTime bookingOpensAt,
            OffsetDateTime bookingClosesAt,
            String audience, UUID subjectId, Integer batchYear) {
        TargetRequest target() {
            return new TargetRequest(audience, subjectId, batchYear);
        }
    }

    public record ExaminationResponse(UUID id, String title, String description,
            OffsetDateTime startsAt, OffsetDateTime endsAt, String venue, Integer capacity,
            Integer maxMarks, String status, OffsetDateTime bookingOpensAt, OffsetDateTime bookingClosesAt,
            String audience, UUID subjectId, String subjectCode, String subjectName, Short batchYear) {
        static ExaminationResponse from(Examination exam) {
            return new ExaminationResponse(exam.getId(), exam.getTitle(), exam.getDescription(),
                    exam.getStartsAt(), exam.getEndsAt(), exam.getVenue(), exam.getCapacity(),
                    exam.getMaxMarks(), exam.getStatus(),
                    exam.getBookingOpensAt(), exam.getBookingClosesAt(), exam.getAudience(),
                    exam.getSubject() == null ? null : exam.getSubject().getId(),
                    exam.getSubject() == null ? null : exam.getSubject().getCode(),
                    exam.getSubject() == null ? null : exam.getSubject().getName(),
                    exam.getTargetBatchYear());
        }
    }
}
