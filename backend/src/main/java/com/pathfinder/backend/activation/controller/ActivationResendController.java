package com.pathfinder.backend.activation.controller;

import com.pathfinder.backend.activation.service.ActivationResendService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.UUID;

@RestController
public class ActivationResendController {
    private final ActivationResendService service;

    public ActivationResendController(ActivationResendService service) {
        this.service = service;
    }

    @PostMapping("/api/admin/students/{profileId}/resend-activation")
    public Map<String, String> resend(@PathVariable UUID profileId) {
        service.resend(profileId);
        return Map.of("message", "A new activation email has been sent.");
    }
}
