package com.pathfinder.backend.it;

import com.pathfinder.backend.email.service.ResendEmailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.regex.Pattern;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Whole application against a throwaway local PostgreSQL: Flyway, JPA validation and real sessions. */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "PATHFINDER_IT_DB_URL",
        matches = "jdbc:postgresql://(localhost|127\\.0\\.0\\.1)(:\\d+)?/.*")
class ApplicationFlowPostgresIT {
    private static final String ADMIN = "admin@it.invalid";
    private static final String STUDENT = "student@it.invalid";
    private static final String ADMIN_PASSWORD = "it-admin-password";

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
    }

    @Autowired private MockMvc mvc;
    @MockitoBean private ResendEmailService emails;

    @Test
    void registrationThroughResultsSuspensionAndPasswordReset() throws Exception {
        send(post("/api/registrations"), null, """
                {"email":"%s","firstName":"Test","lastName":"Student","nic":"200012345678",
                 "school":"Test College","alExamYear":2027}""".formatted(STUDENT))
                .andExpect(status().is2xxSuccessful());

        MockHttpSession admin = login(ADMIN, ADMIN_PASSWORD);
        String userId = body(mvc.perform(get("/api/admin/registrations/pending").session(admin))
                .andExpect(status().isOk()), "studentId");
        send(post("/api/admin/registrations/" + userId + "/review"), admin,
                "{\"decision\":\"APPROVED\",\"remarks\":\"\"}").andExpect(status().isOk());
        String profileId = body(mvc.perform(get("/api/admin/students").session(admin)), "id");

        send(post("/api/admin/students/" + profileId + "/resend-activation"), admin, "{}")
                .andExpect(status().isOk());
        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(emails, org.mockito.Mockito.times(2)).sendActivationEmail(eq(STUDENT), link.capture());
        send(post("/api/activation"), null,
                "{\"token\":\"%s\",\"password\":\"first-password-123\"}".formatted(token(link.getValue())))
                .andExpect(status().is2xxSuccessful());

        MockHttpSession student = login(STUDENT, "first-password-123");

        String examJson = """
                {"title":"Term 1","startsAt":"2099-01-01T09:00:00Z","endsAt":"2099-01-01T12:00:00Z",
                 "venue":"Hall","capacity":50,"maxMarks":100}""";
        String examId = body(send(post("/api/admin/examinations"), admin, examJson)
                .andExpect(status().isCreated()), "id");
        send(put("/api/admin/examinations/" + examId), admin, examJson.replace("Hall", "Room 2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.venue").value("Room 2"));
        send(put("/api/admin/examinations/" + examId + "/status"), admin, "{\"status\":\"PUBLISHED\"}")
                .andExpect(status().isOk());
        mvc.perform(get("/api/student/examinations").session(student))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].venue").value("Room 2"));
        send(post("/api/admin/examinations/" + examId + "/results"), admin,
                "{\"studentEmail\":\"%s\",\"marksObtained\":75,\"grade\":\"A\",\"publish\":true}"
                        .formatted(STUDENT)).andExpect(status().isOk());
        mvc.perform(get("/api/student/results").session(student))
                .andExpect(status().isOk()).andExpect(jsonPath("$.termResults[0].grade").value("A"));
        send(put("/api/admin/examinations/" + examId + "/status"), admin, "{\"status\":\"CANCELLED\"}")
                .andExpect(status().isBadRequest());
        send(put("/api/admin/examinations/" + examId), admin, examJson.replace("100}", "50}"))
                .andExpect(status().isBadRequest());

        send(put("/api/admin/students/" + profileId), admin,
                "{\"firstName\":\"Edited\",\"lastName\":\"Student\",\"nic\":\"200012345678\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("Edited"));
        mvc.perform(get("/api/student/profile").session(student)).andExpect(status().isOk());

        send(put("/api/admin/students/" + profileId + "/status"), admin, "{\"suspended\":true}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.accountStatus").value("SUSPENDED"));
        mvc.perform(get("/api/student/profile").session(student)).andExpect(status().isUnauthorized());
        attempt(STUDENT, "first-password-123").andExpect(status().isUnauthorized());
        send(put("/api/admin/students/" + profileId + "/status"), admin, "{\"suspended\":false}")
                .andExpect(status().isOk());
        MockHttpSession again = login(STUDENT, "first-password-123");

        send(post("/api/password-reset/request"), null, "{\"email\":\"nobody@it.invalid\"}")
                .andExpect(status().isAccepted());
        send(post("/api/password-reset/request"), null, "{\"email\":\"%s\"}".formatted(STUDENT))
                .andExpect(status().isAccepted());
        ArgumentCaptor<String> reset = ArgumentCaptor.forClass(String.class);
        verify(emails, timeout(5000)).sendPasswordResetEmail(anyString(), reset.capture());
        String confirm = "{\"token\":\"%s\",\"password\":\"second-password-456\"}"
                .formatted(token(reset.getValue()));
        send(post("/api/password-reset/confirm"), null, confirm).andExpect(status().isOk());
        send(post("/api/password-reset/confirm"), null, confirm).andExpect(status().isBadRequest());
        mvc.perform(get("/api/student/profile").session(again)).andExpect(status().isUnauthorized());
        login(STUDENT, "second-password-456");

        for (int i = 0; i < 5; i++) {
            attempt(STUDENT, "wrong-password").andExpect(status().isUnauthorized());
        }
        attempt(STUDENT, "second-password-456").andExpect(status().isTooManyRequests());
    }

    private ResultActions send(MockHttpServletRequestBuilder request, MockHttpSession session,
            String json) throws Exception {
        if (session != null) {
            request.session(session);
        }
        return mvc.perform(request.with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions attempt(String email, String password) throws Exception {
        return send(post("/api/auth/login"), null,
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    private MockHttpSession login(String email, String password) throws Exception {
        return (MockHttpSession) attempt(email, password).andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }

    private static String body(ResultActions actions, String field) throws Exception {
        var matcher = Pattern.compile("\"" + field + "\":\"([^\"]+)\"")
                .matcher(actions.andReturn().getResponse().getContentAsString());
        if (!matcher.find()) {
            throw new AssertionError("Missing field " + field);
        }
        return matcher.group(1);
    }

    private static String token(String url) {
        return url.substring(url.indexOf("token=") + 6);
    }
}
