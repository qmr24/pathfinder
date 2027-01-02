package com.pathfinder.backend.resource.controller;

import com.pathfinder.backend.config.DatabaseUserDetailsService;
import com.pathfinder.backend.config.SecurityConfig;
import com.pathfinder.backend.resource.entity.StudyMaterial;
import com.pathfinder.backend.resource.service.StudyMaterialService;
import com.pathfinder.backend.user.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudyMaterialController.class)
@EnableWebSecurity
@Import(SecurityConfig.class)
class StudyMaterialControllerTest {
    @Autowired private MockMvc mockMvc;
    @MockitoBean private DatabaseUserDetailsService userDetailsService;
    @MockitoBean private StudyMaterialService service;

    @Test
    void studentCanRetrievePublishedResourceMetadata() throws Exception {
        when(service.listForStudent("student")).thenReturn(java.util.List.of());

        mockMvc.perform(get("/api/student/resources").with(user("student").roles("STUDENT")))
                .andExpect(status().isOk());
        verify(service).listForStudent("student");
    }

    @Test
    void unauthenticatedUserCannotRetrieveStudentResourceMetadata() throws Exception {
        mockMvc.perform(get("/api/student/resources"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }

    @Test
    void nonStudentRoleCannotRetrieveStudentResourceMetadata() throws Exception {
        mockMvc.perform(get("/api/student/resources").with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);
    }

    @Test
    void adminCanCreateResourceWithExternalHttpsUrl() throws Exception {
        User admin = new User("admin@example.com", "ADMIN", "ACTIVE");
        StudyMaterial material = new StudyMaterial("Notes", null, "notes.pdf",
                "https://drive.google.com/file/d/example/view", "application/pdf", 10L, null, admin);
        when(service.create(eq("admin"), any(), any(), any(), any(), any(), any(), any(), anyBoolean(), any()))
                .thenReturn(material);

        mockMvc.perform(post("/api/admin/resources").with(user("admin").roles("ADMIN")).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Notes","description":null,"fileName":"notes.pdf",
                                 "filePath":"https://drive.google.com/file/d/example/view",
                                 "fileType":"application/pdf","fileSize":10,"category":null,"published":false}
                                """))
                .andExpect(status().isCreated());
        verify(service).create(eq("admin"), eq("Notes"), isNull(), eq("notes.pdf"),
                eq("https://drive.google.com/file/d/example/view"), eq("application/pdf"),
                eq(10L), isNull(), eq(false), any());
    }

    @Test
    void adminCannotCreateResourceWithUnsafeOrMalformedUrl() throws Exception {
        for (String url : new String[] {"javascript:alert(1)", "data:text/html,hello", "file:///etc/passwd", "https:///missing-host"}) {
            mockMvc.perform(post("/api/admin/resources").with(user("admin").roles("ADMIN")).with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"title":"Notes","description":null,"fileName":"notes.pdf",
                                     "filePath":"%s","fileType":"application/pdf","fileSize":10,
                                     "category":null,"published":false}
                                    """.formatted(url)))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(service);
    }

    @Test
    void onlyAdministratorCanDeleteResourceMetadata() throws Exception {
        String id = java.util.UUID.randomUUID().toString();
        mockMvc.perform(delete("/api/admin/resources/" + id)
                        .with(user("student").roles("STUDENT")).with(csrf()))
                .andExpect(status().isForbidden());
        verifyNoInteractions(service);

        mockMvc.perform(delete("/api/admin/resources/" + id)
                        .with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isNoContent());
        verify(service).delete("admin", java.util.UUID.fromString(id));
    }
}
