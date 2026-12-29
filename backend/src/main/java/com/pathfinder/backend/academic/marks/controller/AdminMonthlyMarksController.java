package com.pathfinder.backend.academic.marks.controller;

import com.pathfinder.backend.academic.marks.entity.MonthlyMark;
import com.pathfinder.backend.academic.marks.service.AdminMonthlyMarksService;
import com.pathfinder.backend.academic.marks.service.AdminMonthlyMarksService.RosterMark;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
public class AdminMonthlyMarksController {
    private final AdminMonthlyMarksService service;

    public AdminMonthlyMarksController(AdminMonthlyMarksService service) {
        this.service = service;
    }

    @GetMapping("/api/admin/assessments/{assessmentId}/marks")
    public List<RosterMark> getRoster(
            Authentication authentication,
            @PathVariable UUID assessmentId) {
        return service.getRoster(authentication.getName(), assessmentId);
    }

    @PutMapping("/api/admin/assessments/{assessmentId}/marks/{studentProfileId}")
    public ResponseEntity<MarkResponse> saveMark(
            Authentication authentication,
            @PathVariable UUID assessmentId,
            @PathVariable UUID studentProfileId,
            @Valid @RequestBody MarkRequest request) {
        MonthlyMark mark = service.saveDraft(authentication.getName(), assessmentId,
                studentProfileId, request.marksObtained(), request.grade(), request.remarks());
        return ResponseEntity.ok(MarkResponse.from(mark));
    }

    @PutMapping("/api/admin/assessments/{assessmentId}/publication")
    public ResponseEntity<PublicationResponse> setPublished(
            Authentication authentication,
            @PathVariable UUID assessmentId,
            @Valid @RequestBody PublicationRequest request) {
        int count = service.setPublished(authentication.getName(), assessmentId, request.published());
        return ResponseEntity.ok(new PublicationResponse(count, request.published()));
    }

    public record MarkRequest(
            @NotNull @DecimalMin("0.00") BigDecimal marksObtained,
            @Size(max = 20) String grade,
            @Size(max = 5000) String remarks) {}

    public record PublicationRequest(boolean published) {}

    public record PublicationResponse(int updatedCount, boolean published) {}

    public record MarkResponse(
            UUID id,
            BigDecimal marksObtained,
            String grade,
            String remarks,
            String status,
            OffsetDateTime publishedAt) {
        static MarkResponse from(MonthlyMark mark) {
            return new MarkResponse(mark.getId(), mark.getMarksObtained(), mark.getGrade(),
                    mark.getRemarks(), mark.getStatus(), mark.getPublishedAt());
        }
    }
}
