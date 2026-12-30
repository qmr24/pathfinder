package com.pathfinder.backend.student.controller;

import com.pathfinder.backend.config.DatabaseUserDetailsService;
import com.pathfinder.backend.config.SecurityConfig;
import com.pathfinder.backend.student.service.StudentProfileService;
import com.pathfinder.backend.student.entity.StudentProfile;
import com.pathfinder.backend.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudentProfileController.class)
@EnableWebSecurity
@Import(SecurityConfig.class)
class StudentProfileControllerTest {
    @Autowired private MockMvc mockMvc;
    @MockitoBean private DatabaseUserDetailsService userDetailsService;
    @MockitoBean private StudentProfileService service;

    @Test
    void onlyStudentSessionCanReadOwnProfileEndpoint() throws Exception {
        User student = new User("student@example.com", "STUDENT", "ACTIVE");
        StudentProfile profile = new StudentProfile(student, "Asha", "Perera", null, null, null);
        when(service.getOwnProfile("student")).thenReturn(profile);
        mockMvc.perform(get("/api/student/profile").with(user("student").roles("STUDENT")))
                .andExpect(status().isOk());
        verify(service).getOwnProfile("student");
    }

    @Test
    void adminCannotReadStudentProfileEndpoint() throws Exception {
        mockMvc.perform(get("/api/student/profile").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }
}
