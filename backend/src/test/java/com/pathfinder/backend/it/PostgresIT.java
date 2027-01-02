package com.pathfinder.backend.it;

import com.pathfinder.backend.email.service.ResendEmailService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Shared setup for tests against a throwaway local PostgreSQL. Each test removes what it created. */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "PATHFINDER_IT_DB_URL",
        matches = "jdbc:postgresql://(localhost|127\\.0\\.0\\.1)(:\\d+)?/.*")
abstract class PostgresIT {
    static final String ADMIN = "admin@it.invalid";
    static final String ADMIN_PASSWORD = "it-admin-password";
    static final String PASSWORD = "student-password-123";

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        String url = System.getenv("PATHFINDER_IT_DB_URL");
        String password = System.getenv("PATHFINDER_IT_DB_PASSWORD");
        registry.add("spring.datasource.url", () -> url);
        registry.add("spring.datasource.username", () -> "postgres");
        registry.add("spring.datasource.password", () -> password);
        registry.add("spring.flyway.url", () -> url);
        registry.add("spring.flyway.user", () -> "postgres");
        registry.add("spring.flyway.password", () -> password);
        registry.add("ADMIN_EMAIL", () -> ADMIN);
        registry.add("ADMIN_PASSWORD", () -> ADMIN_PASSWORD);
        registry.add("resend.api-key", () -> "unused");
        registry.add("resend.from-email", () -> "no-reply@it.invalid");
        registry.add("pathfinder.contact-recipient-email", () -> "team@it.invalid");
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordEncoder encoder;
    @MockitoBean ResendEmailService emails;

    private final List<UUID> users = new ArrayList<>();

    record Student(UUID userId, UUID profileId, String email) {}

    Student student(String firstName) {
        UUID userId = UUID.randomUUID();
        UUID profileId = UUID.randomUUID();
        String email = firstName.toLowerCase() + "-" + userId.toString().substring(0, 8) + "@it.invalid";
        jdbc.update("insert into users(id, email, password_hash, role, account_status) values (?,?,?,'STUDENT','ACTIVE')",
                userId, email, encoder.encode(PASSWORD));
        jdbc.update("insert into student_profiles(id, user_id, first_name, last_name) values (?,?,?,'Test')",
                profileId, userId, firstName);
        users.add(userId);
        return new Student(userId, profileId, email);
    }

    @AfterEach
    void removeStudents() {
        for (UUID id : users) {
            String profile = "(select id from student_profiles where user_id = ?)";
            jdbc.update("delete from attendance_records where student_profile_id in " + profile, id);
            jdbc.update("delete from student_subjects where student_profile_id in " + profile, id);
            jdbc.update("delete from exam_bookings where student_id = ?", id);
            jdbc.update("delete from account_activation_tokens where user_id = ?", id);
            jdbc.update("delete from student_profiles where user_id = ?", id);
            jdbc.update("delete from users where id = ?", id);
        }
        users.clear();
    }

    ResultActions send(MockHttpServletRequestBuilder request, MockHttpSession session, String json)
            throws Exception {
        if (session != null) {
            request.session(session);
        }
        return mvc.perform(request.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    ResultActions attempt(String email, String password) throws Exception {
        return send(post("/api/auth/login"), null,
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    MockHttpSession login(String email, String password) throws Exception {
        return (MockHttpSession) attempt(email, password).andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }
}
