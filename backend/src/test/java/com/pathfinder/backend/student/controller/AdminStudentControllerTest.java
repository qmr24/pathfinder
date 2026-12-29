package com.pathfinder.backend.student.controller;

import com.pathfinder.backend.config.DatabaseUserDetailsService;
import com.pathfinder.backend.config.SecurityConfig;
import com.pathfinder.backend.student.service.AdminStudentService;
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

@WebMvcTest(AdminStudentController.class)
@EnableWebSecurity
@Import(SecurityConfig.class)
class AdminStudentControllerTest {
    @Autowired private MockMvc mockMvc;
    @MockitoBean private DatabaseUserDetailsService userDetailsService;
    @MockitoBean private AdminStudentService service;

    @Test
    void adminCanSearchStudentsWithFilters() throws Exception {
        when(service.search("admin", "Ana", "ACTIVE")).thenReturn(List.of());
        mockMvc.perform(get("/api/admin/students?query=Ana&status=ACTIVE")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        verify(service).search("admin", "Ana", "ACTIVE");
    }

    @Test
    void studentsCannotSearchAdminStudentRecords() throws Exception {
        mockMvc.perform(get("/api/admin/students")
                        .with(user("student").roles("STUDENT")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void unauthenticatedRequestsCannotSearchAdminStudentRecords() throws Exception {
        mockMvc.perform(get("/api/admin/students")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void studentCannotReadAdminStudentDetails() throws Exception {
        mockMvc.perform(get("/api/admin/students/" + UUID.randomUUID())
                        .with(user("student").roles("STUDENT")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
}
