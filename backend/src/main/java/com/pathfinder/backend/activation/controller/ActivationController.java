package com.pathfinder.backend.activation.controller;

import com.pathfinder.backend.activation.dto.ActivateAccountRequest;
import com.pathfinder.backend.activation.service.AccountActivationService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/activation")
public class ActivationController {

    private final AccountActivationService activationService;

    public ActivationController(
            AccountActivationService activationService) {
        this.activationService = activationService;
    }

    @PostMapping
    public ResponseEntity<ActivationResponse> activateAccount(
            @Valid @RequestBody ActivateAccountRequest request) {

        try {
            activationService.activateAccount(
                    request.token(),
                    request.password()
            );

            return ResponseEntity.ok(
                    new ActivationResponse(
                            "Your account has been activated successfully. You can now log in."
                    )
            );

        } catch (IllegalArgumentException exception) {
            return ResponseEntity
                    .status(HttpStatus.BAD_REQUEST)
                    .body(new ActivationResponse(
                            "Invalid or expired activation link."
                    ));
        }
    }

    public record ActivationResponse(String message) {}
}
