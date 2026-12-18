package com.pathfinder.backend.activation.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ActivateAccountRequest(

        @NotBlank(message = "Activation token is required.")
        String token,

        @NotBlank(message = "Password is required.")
        @Size(min = 12, max = 72,
              message = "Password must contain between 12 and 72 characters.")
        String password

) {}
