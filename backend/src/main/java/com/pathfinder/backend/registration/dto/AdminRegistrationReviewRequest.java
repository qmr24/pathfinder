package com.pathfinder.backend.registration.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AdminRegistrationReviewRequest(

        @NotBlank(message = "Decision is required.")
        @Pattern(
                regexp = "(?i)APPROVED|REJECTED",
                message = "Decision must be APPROVED or REJECTED."
        )
        String decision,

        @Size(max = 10000, message = "Remarks are too long.")
        String remarks

) {}
