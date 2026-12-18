
package com.pathfinder.backend.registration.controller;

import com.pathfinder.backend.registration.dto.StudentRegistrationRequest;
import com.pathfinder.backend.registration.service.RegistrationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/registrations")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(
            RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping
    public ResponseEntity<RegistrationResponse> registerStudent(
            @Valid @RequestBody StudentRegistrationRequest request) {

        UUID userId = registrationService.registerStudent(request);

        RegistrationResponse response = new RegistrationResponse(
                "Registration submitted successfully. Await admin approval.",
                userId
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    public record RegistrationResponse(
            String message,
            UUID userId
    ) {}
}
