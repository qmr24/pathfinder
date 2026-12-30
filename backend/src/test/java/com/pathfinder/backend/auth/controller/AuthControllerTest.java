package com.pathfinder.backend.auth.controller;

import com.pathfinder.backend.auth.dto.AuthUserResponse;
import com.pathfinder.backend.auth.service.AuthService;
import com.pathfinder.backend.config.DatabaseUserDetailsService;
import com.pathfinder.backend.config.SecurityConfig;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@WebMvcTest(controllers = AuthController.class)
@EnableWebSecurity
@Import({SecurityConfig.class, AuthControllerTest.RoleProbeController.class})
class AuthControllerTest {
    @Autowired private MockMvc mockMvc;
    @MockitoBean private DatabaseUserDetailsService userDetailsService;
    @MockitoBean private AuthService authService;

    @Test
    void successfulLoginCreatesSessionAndReturnsOnlySafeUserFields() throws Exception {
        AuthUserResponse admin = safeUser("admin@example.com", "ADMIN");
        when(authService.login("admin@example.com", "password-value", null))
                .thenReturn(new AuthService.LoginResult(authentication(admin), admin));

        CsrfSession csrf = csrfSession();
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .session(csrf.session())
                        .header("X-CSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@example.com\",\"password\":\"password-value\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.*", hasSize(3)))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(jsonPath("$.sessionId").doesNotExist())
                .andReturn();

        assertSafeUserJson(login.getResponse().getContentAsString(), admin);
        assertNotNull(csrf.session().getAttribute("SPRING_SECURITY_CONTEXT"));
        verify(authService).login("admin@example.com", "password-value", null);

        when(authService.getCurrentUser("admin@example.com")).thenReturn(admin);
        MvcResult currentUser = mockMvc.perform(get("/api/auth/me").session(csrf.session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.*", hasSize(3)))
                .andReturn();
        assertSafeUserJson(currentUser.getResponse().getContentAsString(), admin);
    }

    @Test
    void invalidCredentialsReturnGenericUnauthorizedResponse() throws Exception {
        when(authService.login("student@example.com", "wrong-password", null))
                .thenThrow(new BadCredentialsException("sensitive backend diagnostic"));
        CsrfSession csrf = csrfSession();

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .session(csrf.session())
                        .header("X-CSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"student@example.com\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertTrue(body.contains("Invalid email or password."));
        assertFalse(body.contains("sensitive backend diagnostic"));
        assertFalse(body.contains("wrong-password"));
        assertNull(csrf.session().getAttribute("SPRING_SECURITY_CONTEXT"));
    }

    @Test
    void unauthenticatedCurrentSessionIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(authService);
    }

    @Test
    void logoutInvalidatesSessionAndUnauthenticatesFollowingRequests() throws Exception {
        CsrfSession csrf = loginAs("student@example.com", "STUDENT");

        mockMvc.perform(post("/api/auth/logout")
                        .session(csrf.session())
                        .header("X-CSRF-TOKEN", csrf.token()))
                .andExpect(status().isNoContent());

        assertTrue(csrf.session().isInvalid());
        mockMvc.perform(get("/api/auth/me")
                        .cookie(new Cookie("JSESSIONID", csrf.sessionId())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginWithoutCsrfTokenIsRejectedBeforeAuthentication() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"student@example.com\",\"password\":\"password-value\"}"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(authService);
    }

    @Test
    void logoutWithoutCsrfTokenIsRejectedAndSessionRemainsValid() throws Exception {
        CsrfSession csrf = loginAs("student@example.com", "STUDENT");

        mockMvc.perform(post("/api/auth/logout").session(csrf.session()))
                .andExpect(status().isForbidden());

        assertFalse(csrf.session().isInvalid());
        when(authService.getCurrentUser("student@example.com"))
                .thenReturn(safeUser("student@example.com", "STUDENT"));
        mockMvc.perform(get("/api/auth/me").session(csrf.session()))
                .andExpect(status().isOk());
    }

    @Test
    void loggedInRolesAreEnforcedForAdminAndStudentEndpoints() throws Exception {
        CsrfSession admin = loginAs("admin@example.com", "ADMIN");
        CsrfSession student = loginAs("student@example.com", "STUDENT");

        mockMvc.perform(get("/api/admin/session-probe").session(admin.session()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/student/session-probe").session(admin.session()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/student/session-probe").session(student.session()))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/session-probe").session(student.session()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/session-probe"))
                .andExpect(status().isUnauthorized());
    }

    private CsrfSession loginAs(String email, String role) throws Exception {
        AuthUserResponse user = safeUser(email, role);
        when(authService.login(eq(email), any(), any()))
                .thenReturn(new AuthService.LoginResult(authentication(user), user));
        CsrfSession csrf = csrfSession();
        mockMvc.perform(post("/api/auth/login")
                        .session(csrf.session())
                        .header("X-CSRF-TOKEN", csrf.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"password-value\"}"))
                .andExpect(status().isOk());
        return csrf;
    }

    private CsrfSession csrfSession() throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isOk())
                .andReturn();
        String body = result.getResponse().getContentAsString();
        Matcher headerMatcher = Pattern.compile("\\\"headerName\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").matcher(body);
        Matcher tokenMatcher = Pattern.compile("\\\"token\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").matcher(body);
        assertTrue(headerMatcher.find());
        assertEquals("X-CSRF-TOKEN", headerMatcher.group(1));
        assertTrue(tokenMatcher.find());
        MockHttpSession session = (MockHttpSession) result.getRequest().getSession(false);
        assertNotNull(session);
        return new CsrfSession(session, tokenMatcher.group(1), session.getId());
    }

    private static Authentication authentication(AuthUserResponse user) {
        return UsernamePasswordAuthenticationToken.authenticated(
                user.email(), null, Set.of(new SimpleGrantedAuthority("ROLE_" + user.role())));
    }

    private static AuthUserResponse safeUser(String email, String role) {
        return new AuthUserResponse(UUID.nameUUIDFromBytes(email.getBytes()), email, role);
    }

    private void assertSafeUserJson(String body, AuthUserResponse expected) throws Exception {
        Matcher matcher = Pattern.compile("\\\"([A-Za-z][A-Za-z0-9]*)\\\"\\s*:").matcher(body);
        java.util.Set<String> fields = new java.util.HashSet<>();
        while (matcher.find()) fields.add(matcher.group(1));
        assertEquals(Set.of("id", "email", "role"), fields);
        assertTrue(body.contains(expected.id().toString()));
        assertTrue(body.contains(expected.email()));
        assertTrue(body.contains(expected.role()));
        assertFalse(body.toLowerCase().contains("password"));
        assertFalse(body.toLowerCase().contains("token"));
        assertFalse(body.toLowerCase().contains("session"));
    }

    private record CsrfSession(MockHttpSession session, String token, String sessionId) {}
    @RestController
    static class RoleProbeController {
        @GetMapping("/api/admin/session-probe")
        String admin() { return "ok"; }

        @GetMapping("/api/student/session-probe")
        String student() { return "ok"; }
    }
}
