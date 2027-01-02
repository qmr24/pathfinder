package com.pathfinder.backend.registration.controller;

import com.pathfinder.backend.config.DatabaseUserDetailsService;
import com.pathfinder.backend.config.SecurityConfig;
import com.pathfinder.backend.registration.dto.StudentRegistrationRequest;
import com.pathfinder.backend.registration.service.RegistrationService;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RegistrationController.class)
@EnableWebSecurity
@Import(SecurityConfig.class)
class RegistrationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DatabaseUserDetailsService userDetailsService;

    @MockitoBean
    private StudentProfileRepository studentProfileRepository;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private RegistrationService registrationService;

    @Test
    void validRegistrationReturnsCreated() throws Exception {
        UUID studentId = UUID.randomUUID();

        when(registrationService.registerStudent(any(StudentRegistrationRequest.class)))
                .thenReturn(studentId);

        mockMvc.perform(post("/api/registrations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "student@example.com",
                                  "firstName": "John",
                                  "lastName": "Smith",
                                  "phoneNumber": "0771234567",
                                  "dateOfBirth": "2005-05-10",
                                  "address": "Colombo",
                                  "nic": "200512345V",
                                  "school": "Example School",
                                  "alExamYear": 2026
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message")
                        .value("Registration submitted successfully. Await admin approval."))
                .andExpect(jsonPath("$.userId").value(studentId.toString()));

        verify(registrationService).registerStudent(any(StudentRegistrationRequest.class));
    }

    @Test
    void invalidRegistrationReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/registrations")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "student@example.com",
                                  "firstName": "John",
                                  "lastName": "Smith",
                                  "nic": "INVALID",
                                  "school": "Example School",
                                  "alExamYear": 2026
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(registrationService);
    }

    @Test
    void registrationWithoutCsrfTokenIsRejected() throws Exception {
        mockMvc.perform(post("/api/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "student@example.com",
                                  "firstName": "John",
                                  "lastName": "Smith",
                                  "nic": "200512345V",
                                  "school": "Example School",
                                  "alExamYear": 2026
                                }
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(registrationService);
    }
}
