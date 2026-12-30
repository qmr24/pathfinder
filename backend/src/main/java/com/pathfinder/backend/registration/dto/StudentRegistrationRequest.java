package com.pathfinder.backend.registration.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record StudentRegistrationRequest(

        @NotBlank(message = "Email is required")
        @Email(message = "Please provide a valid email address")
        @Size(max = 255)
        String email,

        @NotBlank(message = "First name is required")
        @Size(max = 100)
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100)
        String lastName,

        @Size(max = 30)
        String phoneNumber,

        @Past(message = "Date of birth must be in the past")
        LocalDate dateOfBirth,

        @Size(max = 500, message = "Address cannot exceed 500 characters")
        String address,

        @NotBlank(message = "NIC is required")
        @Pattern(
                regexp = "(?i)^([0-9]{9}[VX]|[0-9]{12})$",
                message = "Enter a valid Sri Lankan NIC number"
        )
        String nic,

        @NotBlank(message = "School is required")
        @Size(max = 200, message = "School name cannot exceed 200 characters")
        String school,

        @NotNull(message = "A/L examination year is required")
        @Min(value = 2000, message = "Invalid A/L examination year")
        @Max(value = 2100, message = "Invalid A/L examination year")
        Integer alExamYear

) {
}
