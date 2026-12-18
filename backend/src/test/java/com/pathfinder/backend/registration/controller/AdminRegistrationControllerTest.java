package com.pathfinder.backend.registration.controller;

import com.pathfinder.backend.config.DatabaseUserDetailsService;
import com.pathfinder.backend.config.SecurityConfig;
import com.pathfinder.backend.registration.service.AdminRegistrationReviewService;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.student.repository.StudentProfileRepository;
import com.pathfinder.backend.user.entity.User;
import com.pathfinder.backend.user.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminRegistrationController.class)
@EnableWebSecurity
@Import(SecurityConfig.class)
class AdminRegistrationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private DatabaseUserDetailsService userDetailsService;

    @MockitoBean
    private StudentProfileRepository studentProfileRepository;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private AdminRegistrationReviewService reviewService;

    private final UUID adminId = UUID.randomUUID();
    private final UUID studentId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        UserDetails admin = org.springframework.security.core.userdetails.User
                .withUsername("admin@example.com")
                .password(passwordEncoder.encode("test-password"))
                .roles("ADMIN")
                .build();

        UserDetails student = org.springframework.security.core.userdetails.User
                .withUsername("student@example.com")
                .password(passwordEncoder.encode("test-password"))
                .roles("STUDENT")
                .build();

        when(userDetailsService.loadUserByUsername("admin@example.com"))
                .thenReturn(admin);
        when(userDetailsService.loadUserByUsername("student@example.com"))
                .thenReturn(student);
    }

    @Test
    void adminCanRetrievePendingApplications() throws Exception {
        User student = mock(User.class);
        when(student.getId()).thenReturn(studentId);
        when(student.getEmail()).thenReturn("student@example.com");

        StudentProfile profile = mock(StudentProfile.class);
        when(profile.getUser()).thenReturn(student);
        when(profile.getFirstName()).thenReturn("Alex");
        when(profile.getLastName()).thenReturn("Perera");
        when(profile.getPhoneNumber()).thenReturn("0771234567");
        when(profile.getDateOfBirth()).thenReturn(LocalDate.of(2005, 5, 10));
        when(profile.getAddress()).thenReturn("Colombo");
        when(profile.getCreatedAt())
                .thenReturn(OffsetDateTime.parse("2026-12-18T10:00:00+05:30"));

        when(studentProfileRepository
                .findAllByUser_AccountStatusOrderByCreatedAtAsc("PENDING"))
                .thenReturn(List.of(profile));

        mockMvc.perform(get("/api/admin/registrations/pending")
                        .with(httpBasic("admin@example.com", "test-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(studentId.toString()))
                .andExpect(jsonPath("$[0].email").value("student@example.com"))
                .andExpect(jsonPath("$[0].firstName").value("Alex"))
                .andExpect(jsonPath("$[0].lastName").value("Perera"))
                .andExpect(jsonPath("$[0].phoneNumber").value("0771234567"))
                .andExpect(jsonPath("$[0].address").value("Colombo"));

        verify(studentProfileRepository)
                .findAllByUser_AccountStatusOrderByCreatedAtAsc("PENDING");
    }

    @Test
    void adminCanApproveApplication() throws Exception {
        User admin = mock(User.class);
        when(admin.getId()).thenReturn(adminId);
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(admin));

        mockMvc.perform(post("/api/admin/registrations/{studentId}/review", studentId)
                        .with(httpBasic("admin@example.com", "test-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "decision": "APPROVED",
                                  "remarks": "Application verified."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Application approved successfully."));

        verify(reviewService).reviewApplication(
                studentId, adminId, "APPROVED", "Application verified."
        );
    }

    @Test
    void adminCanRejectApplication() throws Exception {
        User admin = mock(User.class);
        when(admin.getId()).thenReturn(adminId);
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(admin));

        mockMvc.perform(post("/api/admin/registrations/{studentId}/review", studentId)
                        .with(httpBasic("admin@example.com", "test-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "decision": "REJECTED",
                                  "remarks": "Required information is missing."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message")
                        .value("Application rejected successfully."));

        verify(reviewService).reviewApplication(
                studentId, adminId, "REJECTED", "Required information is missing."
        );
    }

    @Test
    void studentCannotRetrievePendingApplications() throws Exception {
        mockMvc.perform(get("/api/admin/registrations/pending")
                        .with(httpBasic("student@example.com", "test-password")))
                .andExpect(status().isForbidden());

        verifyNoInteractions(studentProfileRepository);
    }

    @Test
    void unauthenticatedUserCannotRetrievePendingApplications() throws Exception {
        mockMvc.perform(get("/api/admin/registrations/pending"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(studentProfileRepository);
    }

    @Test
    void invalidReviewDecisionIsRejected() throws Exception {
        mockMvc.perform(post("/api/admin/registrations/{studentId}/review", studentId)
                        .with(httpBasic("admin@example.com", "test-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "decision": "PENDING",
                                  "remarks": "Invalid decision."
                                }
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userRepository, reviewService);
    }
}
