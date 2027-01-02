package com.pathfinder.backend.contact;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** The public contact form. It needs no sign-in, so it is CSRF protected and rate limited. */
@RestController
public class ContactController {
    private static final String SENT = "Thank you. Your message has been sent.";

    private final ContactService service;

    public ContactController(ContactService service) {
        this.service = service;
    }

    /** {@code website} is a hidden field that people never see; only automated senders fill it. */
    public record ContactRequest(
            @NotBlank(message = "Enter your full name.") @Size(max = 120) String fullName,
            @NotBlank(message = "Enter your email address.") @Email(message = "Enter a valid email address.")
            @Size(max = 255) String email,
            @NotBlank(message = "Enter a subject.") @Size(max = 150) String subject,
            @NotBlank(message = "Enter a message.")
            @Size(min = 10, max = 4000, message = "The message must be between 10 and 4000 characters.")
            String message,
            @Size(max = 500) String website) {}

    @PostMapping("/api/contact")
    public Map<String, String> send(@Valid @RequestBody ContactRequest request) {
        if (request.website() == null || request.website().isBlank()) {
            service.send(request.fullName(), request.email(), request.subject(), request.message());
        }
        return Map.of("message", SENT);
    }
}
