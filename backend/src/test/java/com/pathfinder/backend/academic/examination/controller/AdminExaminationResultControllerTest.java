package com.pathfinder.backend.academic.examination.controller;

import com.pathfinder.backend.academic.examination.service.AdminExaminationResultService;
import com.pathfinder.backend.config.DatabaseUserDetailsService;
import com.pathfinder.backend.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminExaminationResultController.class)
@EnableWebSecurity
@Import(SecurityConfig.class)
class AdminExaminationResultControllerTest {
    @Autowired private MockMvc mockMvc;

    @MockitoBean private DatabaseUserDetailsService userDetailsService;
    @MockitoBean private AdminExaminationResultService service;

    @Test
    void studentCannotCreateTermResult() throws Exception {
        mockMvc.perform(post("/api/admin/examinations/{id}/results", UUID.randomUUID())
                        .with(user("student@example.com").roles("STUDENT"))
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"studentEmail\":\"student@example.com\",\"marksObtained\":50,\"publish\":true}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @Test
    void unauthenticatedUserCannotCreateTermResult() throws Exception {
        mockMvc.perform(post("/api/admin/examinations/{id}/results", UUID.randomUUID())
                        .with(csrf())
                        .contentType("application/json")
                        .content("{\"studentEmail\":\"student@example.com\",\"marksObtained\":50,\"publish\":true}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }
}
