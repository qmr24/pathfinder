package com.pathfinder.backend.academic.subject.controller;

import com.pathfinder.backend.academic.subject.entity.Subject;
import com.pathfinder.backend.academic.subject.service.SubjectService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @GetMapping("/api/admin/subjects")
    public ResponseEntity<List<SubjectResponse>> getAllSubjects() {
        return ResponseEntity.ok(
                subjectService.getAllSubjects()
                        .stream()
                        .map(SubjectResponse::from)
                        .toList()
        );
    }

    @GetMapping("/api/student/subjects")
    public ResponseEntity<List<SubjectResponse>> getActiveSubjects() {
        return ResponseEntity.ok(
                subjectService.getActiveSubjects()
                        .stream()
                        .map(SubjectResponse::from)
                        .toList()
        );
    }

    @PostMapping("/api/admin/subjects")
    public ResponseEntity<SubjectResponse> createSubject(
            Authentication authentication,
            @Valid @RequestBody SubjectRequest request) {

        Subject subject = subjectService.createSubject(
                authentication.getName(),
                request.code(),
                request.name(),
                request.description()
        );

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(SubjectResponse.from(subject));
    }

    @PutMapping("/api/admin/subjects/{id}")
    public ResponseEntity<SubjectResponse> updateSubject(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody SubjectRequest request) {

        Subject subject = subjectService.updateSubject(
                authentication.getName(),
                id,
                request.code(),
                request.name(),
                request.description()
        );

        return ResponseEntity.ok(SubjectResponse.from(subject));
    }

    @PatchMapping("/api/admin/subjects/{id}/status")
    public ResponseEntity<SubjectResponse> setSubjectStatus(
            Authentication authentication,
            @PathVariable UUID id,
            @Valid @RequestBody SubjectStatusRequest request) {

        Subject subject = subjectService.setSubjectActive(
                authentication.getName(),
                id,
                request.active()
        );

        return ResponseEntity.ok(SubjectResponse.from(subject));
    }

    public record SubjectRequest(
            @NotBlank(message = "Subject code is required.")
            @Size(max = 20, message = "Subject code cannot exceed 20 characters.")
            String code,

            @NotBlank(message = "Subject name is required.")
            @Size(max = 150, message = "Subject name cannot exceed 150 characters.")
            String name,

            @Size(max = 5000, message = "Description cannot exceed 5000 characters.")
            String description
    ) {}

    public record SubjectStatusRequest(boolean active) {}

    public record SubjectResponse(
            UUID id,
            String code,
            String name,
            String description,
            boolean active
    ) {
        public static SubjectResponse from(Subject subject) {
            return new SubjectResponse(
                    subject.getId(),
                    subject.getCode(),
                    subject.getName(),
                    subject.getDescription(),
                    subject.isActive()
            );
        }
    }
}
