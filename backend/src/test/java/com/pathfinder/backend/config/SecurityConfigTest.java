package com.pathfinder.backend.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SecurityConfigTest.TestController.class)
@EnableWebSecurity
@Import({
        SecurityConfig.class,
        SecurityConfigTest.TestController.class
})
class SecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private DatabaseUserDetailsService userDetailsService;

    @BeforeEach
    void setUp() {
        UserDetails admin = User.withUsername("admin")
                .password(passwordEncoder.encode("test-password"))
                .roles("ADMIN")
                .build();

        UserDetails student = User.withUsername("student")
                .password(passwordEncoder.encode("test-password"))
                .roles("STUDENT")
                .build();

        when(userDetailsService.loadUserByUsername("admin"))
                .thenReturn(admin);

        when(userDetailsService.loadUserByUsername("student"))
                .thenReturn(student);
    }

    @Test
    void adminCanAccessAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/test")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void studentCannotAccessAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/admin/test")
                        .with(user("student").roles("STUDENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentCanAccessStudentEndpoints() throws Exception {
        mockMvc.perform(get("/api/student/test")
                        .with(user("student").roles("STUDENT")))
                .andExpect(status().isOk());
    }

    @Test
    void adminCannotAccessStudentEndpoints() throws Exception {
        mockMvc.perform(get("/api/student/test")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedUserCannotAccessAdminEndpoints()
            throws Exception {
        mockMvc.perform(get("/api/admin/test"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void studentRegistrationIsPublic() throws Exception {
        mockMvc.perform(post("/api/registrations")
                        .with(csrf()))
                .andExpect(status().isOk());
    }

    @RestController
    public static class TestController {

        @GetMapping("/api/admin/test")
        public ResponseEntity<String> adminEndpoint() {
            return ResponseEntity.ok("Admin access granted");
        }

        @GetMapping("/api/student/test")
        public ResponseEntity<String> studentEndpoint() {
            return ResponseEntity.ok("Student access granted");
        }

        @PostMapping("/api/registrations")
        public ResponseEntity<String> registrationEndpoint() {
            return ResponseEntity.ok("Registration endpoint is public");
        }
    }
}
