package com.pathfinder.backend.academic.enrolment.controller;

import com.pathfinder.backend.academic.enrolment.entity.StudentSubject;
import com.pathfinder.backend.academic.enrolment.service.StudentEnrolmentService;
import com.pathfinder.backend.academic.subject.controller.SubjectController.SubjectResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@RestController
public class StudentEnrolmentController {

    private final StudentEnrolmentService studentEnrolmentService;

    public StudentEnrolmentController(StudentEnrolmentService studentEnrolmentService) {
        this.studentEnrolmentService = studentEnrolmentService;
    }

    @GetMapping("/api/student/enrolments")
    public List<EnrolmentResponse> getEnrolments(Authentication authentication) {
        return studentEnrolmentService.getEnrolments(authentication.getName())
                .stream().map(EnrolmentResponse::from).toList();
    }

    @PutMapping("/api/student/enrolments")
    public ResponseEntity<EnrolmentResponse> setEnrolment(
            Authentication authentication,
            @Valid @RequestBody EnrolmentRequest request) {
        StudentSubject enrolment = studentEnrolmentService.setEnrolment(
                authentication.getName(), request.subjectId(), request.active());
        return ResponseEntity.ok(EnrolmentResponse.from(enrolment));
    }

    @GetMapping("/api/admin/students/{studentProfileId}/enrolments")
    public List<EnrolmentResponse> getStudentEnrolments(Authentication authentication,
            @PathVariable UUID studentProfileId) {
        return studentEnrolmentService.getAdminEnrolments(authentication.getName(), studentProfileId)
                .stream().map(EnrolmentResponse::from).toList();
    }

    @PutMapping("/api/admin/students/{studentProfileId}/enrolments")
    public ResponseEntity<EnrolmentResponse> setStudentEnrolment(Authentication authentication,
            @PathVariable UUID studentProfileId,
            @Valid @RequestBody EnrolmentRequest request) {
        StudentSubject enrolment = studentEnrolmentService.setAdminEnrolment(
                authentication.getName(), studentProfileId, request.subjectId(), request.active());
        return ResponseEntity.ok(EnrolmentResponse.from(enrolment));
    }

    public record EnrolmentRequest(@NotNull UUID subjectId, boolean active) {}

    public record EnrolmentResponse(
            UUID id,
            SubjectResponse subject,
            boolean active,
            OffsetDateTime enrolledAt) {
        static EnrolmentResponse from(StudentSubject enrolment) {
            return new EnrolmentResponse(
                    enrolment.getId(),
                    SubjectResponse.from(enrolment.getSubject()),
                    enrolment.isActive(),
                    enrolment.getEnrolledAt());
        }
    }
}
