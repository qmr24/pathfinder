package com.pathfinder.backend.registration.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class StudentRegistrationRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private StudentRegistrationRequest validRequest(
            String nic, String school, Integer year) {
        return new StudentRegistrationRequest(
                "student@example.com",
                "John",
                "Smith",
                "0771234567",
                null,
                null,
                nic,
                school,
                year
        );
    }

    @Test
    void acceptsValidRegistrationDetails() {
        assertTrue(validator.validate(
                validRequest("200512345V", "Example School", 2026)
        ).isEmpty());
    }

    @Test
    void rejectsMissingNic() {
        assertTrue(validator.validate(
                validRequest("", "Example School", 2026)
        ).stream().anyMatch(v -> v.getPropertyPath().toString().equals("nic")));
    }

    @Test
    void rejectsInvalidNic() {
        assertTrue(validator.validate(
                validRequest("123456789", "Example School", 2026)
        ).stream().anyMatch(v -> v.getPropertyPath().toString().equals("nic")));
    }

    @Test
    void rejectsMissingSchool() {
        assertTrue(validator.validate(
                validRequest("200512345V", " ", 2026)
        ).stream().anyMatch(v -> v.getPropertyPath().toString().equals("school")));
    }

    @Test
    void rejectsMissingAlExamYear() {
        assertTrue(validator.validate(
                validRequest("200512345V", "Example School", null)
        ).stream().anyMatch(v -> v.getPropertyPath().toString().equals("alExamYear")));
    }

    @Test
    void rejectsAlExamYearBelowMinimum() {
        assertTrue(validator.validate(
                validRequest("200512345V", "Example School", 1999)
        ).stream().anyMatch(v -> v.getPropertyPath().toString().equals("alExamYear")));
    }

    @Test
    void rejectsAlExamYearAboveMaximum() {
        assertTrue(validator.validate(
                validRequest("200512345V", "Example School", 2101)
        ).stream().anyMatch(v -> v.getPropertyPath().toString().equals("alExamYear")));
    }
}
