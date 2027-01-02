package com.pathfinder.backend.academic.assessment.controller;

import com.pathfinder.backend.academic.assessment.service.StudentAssessmentService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class StudentAssessmentController {
    private final StudentAssessmentService service;

    public StudentAssessmentController(StudentAssessmentService service) {
        this.service = service;
    }

    @GetMapping("/api/student/assessments")
    public List<StudentAssessmentService.UpcomingAssessment> upcoming(Authentication authentication) {
        return service.upcoming(authentication.getName());
    }
}
