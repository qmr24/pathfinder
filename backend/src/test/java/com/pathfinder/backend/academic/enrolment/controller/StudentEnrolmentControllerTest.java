package com.pathfinder.backend.academic.enrolment.controller;

import com.pathfinder.backend.academic.enrolment.service.StudentEnrolmentService;
import com.pathfinder.backend.config.DatabaseUserDetailsService;
import com.pathfinder.backend.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudentEnrolmentController.class)
@EnableWebSecurity
@Import(SecurityConfig.class)
class StudentEnrolmentControllerTest {
    @Autowired private MockMvc mockMvc;
    @MockitoBean private DatabaseUserDetailsService userDetailsService;
    @MockitoBean private StudentEnrolmentService service;

    @Test
    void adminCanReadSelectedStudentsEnrolments() throws Exception {
        UUID profileId = UUID.randomUUID();
        when(service.getAdminEnrolments("admin", profileId)).thenReturn(List.of());
        mockMvc.perform(get("/api/admin/students/" + profileId + "/enrolments")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        verify(service).getAdminEnrolments("admin", profileId);
    }

    @Test
    void studentCannotReadAnotherStudentsAdminEnrolmentRoute() throws Exception {
        mockMvc.perform(get("/api/admin/students/" + UUID.randomUUID() + "/enrolments")
                        .with(user("student").roles("STUDENT")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
}
