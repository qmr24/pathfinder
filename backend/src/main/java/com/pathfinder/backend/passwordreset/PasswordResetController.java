package com.pathfinder.backend.passwordreset;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/password-reset")
public class PasswordResetController {
    private final PasswordResetService service;

    public PasswordResetController(PasswordResetService service) {
        this.service = service;
    }

    @PostMapping("/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Message request(@Valid @RequestBody ResetRequest request) {
        service.requestReset(request.email());
        return new Message("If an active account uses that address, a reset link is on its way.");
    }

    @PostMapping("/confirm")
    public Message confirm(@Valid @RequestBody ResetConfirmation request) {
        service.resetPassword(request.token(), request.password());
        return new Message("Your password has been changed. You can now sign in.");
    }

    public record ResetRequest(@NotBlank @Email @Size(max = 255) String email) {}

    public record ResetConfirmation(@NotBlank @Size(max = 100) String token,
            @NotBlank @Size(min = 12, max = 72) String password) {}

    public record Message(String message) {}
}
