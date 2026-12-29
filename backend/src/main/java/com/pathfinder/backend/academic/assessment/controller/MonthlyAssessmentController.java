package com.pathfinder.backend.academic.assessment.controller;

import com.pathfinder.backend.academic.assessment.entity.MonthlyAssessment;
import com.pathfinder.backend.academic.assessment.service.MonthlyAssessmentService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
public class MonthlyAssessmentController {

    private final MonthlyAssessmentService monthlyAssessmentService;

    public MonthlyAssessmentController(MonthlyAssessmentService monthlyAssessmentService) {
        this.monthlyAssessmentService = monthlyAssessmentService;
    }

    @GetMapping("/api/admin/assessments")
    public List<AssessmentResponse> getAssessments(Authentication authentication) {
        return monthlyAssessmentService.getAssessments(authentication.getName())
                .stream().map(AssessmentResponse::from).toList();
    }

    @PostMapping("/api/admin/assessments")
    public ResponseEntity<AssessmentResponse> createAssessment(
            Authentication authentication,
            @Valid @RequestBody AssessmentRequest request) {
        MonthlyAssessment assessment = monthlyAssessmentService.createAssessment(
                authentication.getName(), request.subjectId(), request.title(),
                request.year().shortValue(), request.month().shortValue(),
                request.assessmentNumber().shortValue(), request.maxMarks(),
                request.assessmentDate());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(AssessmentResponse.from(assessment));
    }

    public record AssessmentRequest(
            @NotNull UUID subjectId,
            @NotBlank @Size(max = 200) String title,
            @NotNull @Min(2000) @Max(2100) Integer year,
            @NotNull @Min(1) @Max(12) Integer month,
            @NotNull @Positive Integer assessmentNumber,
            @NotNull @Positive Integer maxMarks,
            LocalDate assessmentDate) {}

    public record AssessmentResponse(
            UUID id,
            UUID subjectId,
            String subjectCode,
            String subjectName,
            String title,
            Short year,
            Short month,
            Short assessmentNumber,
            Integer maxMarks,
            LocalDate assessmentDate) {
        static AssessmentResponse from(MonthlyAssessment assessment) {
            return new AssessmentResponse(
                    assessment.getId(), assessment.getSubject().getId(),
                    assessment.getSubject().getCode(), assessment.getSubject().getName(),
                    assessment.getTitle(), assessment.getAssessmentYear(),
                    assessment.getAssessmentMonth(), assessment.getAssessmentNumber(),
                    assessment.getMaxMarks(), assessment.getAssessmentDate());
        }
    }
}
