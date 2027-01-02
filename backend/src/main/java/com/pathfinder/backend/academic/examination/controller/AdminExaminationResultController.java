package com.pathfinder.backend.academic.examination.controller;

import com.pathfinder.backend.academic.examination.entity.ExaminationResult;
import com.pathfinder.backend.academic.examination.service.AdminExaminationResultService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
public class AdminExaminationResultController {
    private final AdminExaminationResultService service;

    public AdminExaminationResultController(AdminExaminationResultService service) {
        this.service = service;
    }

    @GetMapping("/api/admin/examinations/{examinationId}/results")
    public List<ResultResponse> list(Authentication authentication,
            @PathVariable UUID examinationId) {
        return service.list(authentication.getName(), examinationId).stream()
                .map(ResultResponse::from).toList();
    }

    @GetMapping("/api/admin/examinations/{examinationId}/eligible-students")
    public List<AdminExaminationResultService.EligibleStudent> eligibleStudents(
            Authentication authentication, @PathVariable UUID examinationId) {
        return service.eligibleStudents(authentication.getName(), examinationId);
    }

    @PostMapping("/api/admin/examinations/{examinationId}/results")
    public ResponseEntity<ResultResponse> save(Authentication authentication,
            @PathVariable UUID examinationId, @Valid @RequestBody ResultRequest request) {
        ExaminationResult result = service.save(authentication.getName(), examinationId,
                request.studentEmail(), request.marksObtained(), request.grade(), request.publish());
        return ResponseEntity.ok(ResultResponse.from(result));
    }

    public record ResultRequest(
            @NotBlank @Email @Size(max = 255) String studentEmail,
            @NotNull @DecimalMin("0.00") BigDecimal marksObtained,
            @Size(max = 20) String grade,
            boolean publish) {}

    public record ResultResponse(UUID id, String studentEmail, String examinationTitle,
            BigDecimal marksObtained, Integer maxMarks, String grade, String status,
            OffsetDateTime publishedAt) {
        static ResultResponse from(ExaminationResult result) {
            return new ResultResponse(result.getId(), result.getStudent().getEmail(),
                    result.getExamination().getTitle(), result.getMarksObtained(),
                    result.getExamination().getMaxMarks(), result.getGrade(),
                    result.getStatus(), result.getPublishedAt());
        }
    }
}
