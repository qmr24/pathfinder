package com.pathfinder.backend.academic.results.controller;

import com.pathfinder.backend.academic.results.dto.StudentResultsResponse;
import com.pathfinder.backend.academic.results.service.StudentResultsService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class StudentResultsController {

    private final StudentResultsService studentResultsService;

    public StudentResultsController(StudentResultsService studentResultsService) {
        this.studentResultsService = studentResultsService;
    }

    @GetMapping("/api/student/results")
    public ResponseEntity<StudentResultsResponse> getOwnResults(
            Authentication authentication) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(studentResultsService.getResultsForStudent(authentication.getName()));
    }
}
