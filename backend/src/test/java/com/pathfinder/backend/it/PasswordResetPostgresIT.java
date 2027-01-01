package com.pathfinder.backend.it;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpSession;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.after;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PasswordResetPostgresIT extends PostgresIT {

    private String request(String email) throws Exception {
        return send(post("/api/password-reset/request"), null, "{\"email\":\"%s\"}".formatted(email))
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
    }

    private int confirm(String token, String password) throws Exception {
        return send(post("/api/password-reset/confirm"), null,
                "{\"token\":\"%s\",\"password\":\"%s\"}".formatted(token, password))
                .andReturn().getResponse().getStatus();
    }

    private List<String> tokensSent(String email, int count) {
        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(emails, timeout(5000).times(count)).sendPasswordResetEmail(eq(email), link.capture());
        return link.getAllValues().stream().map(url -> url.substring(url.indexOf("token=") + 6)).toList();
    }

    @Test
    void responsesDoNotRevealWhetherAnAccountExists() throws Exception {
        Student known = student("Known");
        assertEquals(request("nobody-here@it.invalid"), request(known.email()));
        tokensSent(known.email(), 1);
        verify(emails, after(500).times(1)).sendPasswordResetEmail(anyString(), anyString());
    }

    @Test
    void linkIsHashedShortLivedAndUsableOnce() throws Exception {
        Student user = student("Once");
        MockHttpSession session = login(user.email(), PASSWORD);
        request(user.email());
        String token = tokensSent(user.email(), 1).getFirst();

        String stored = jdbc.queryForObject(
                "select token_hash from account_activation_tokens where user_id = ?", String.class, user.userId());
        assertTrue(stored.length() == 64 && !stored.equals(token), "only a hash is stored");
        OffsetDateTime expires = jdbc.queryForObject(
                "select expires_at from account_activation_tokens where user_id = ?", OffsetDateTime.class, user.userId());
        Duration lifetime = Duration.between(OffsetDateTime.now(), expires);
        assertTrue(lifetime.toMinutes() >= 28 && lifetime.toMinutes() <= 30, "lifetime was " + lifetime);

        assertEquals(400, confirm(token, "short"));
        assertEquals(400, confirm("not-a-real-token", "replacement-password-1"));
        assertEquals(200, confirm(token, "replacement-password-1"));
        assertEquals(400, confirm(token, "replacement-password-2"));

        assertTrue(jdbc.queryForObject("select password_hash from users where id = ?", String.class, user.userId())
                .startsWith("$2"), "password is stored with the BCrypt encoder");
        mvc.perform(get("/api/student/profile").session(session)).andExpect(status().isUnauthorized());
        attempt(user.email(), PASSWORD).andExpect(status().isUnauthorized());
        login(user.email(), "replacement-password-1");
    }

    @Test
    void expiredAndReplacedLinksAreRejected() throws Exception {
        Student user = student("Expired");
        request(user.email());
        String first = tokensSent(user.email(), 1).getFirst();
        request(user.email());
        String second = tokensSent(user.email(), 2).getLast();
        assertEquals(400, confirm(first, "replacement-password-1"));

        jdbc.update("update account_activation_tokens set expires_at = now() - interval '1 minute' where user_id = ?",
                user.userId());
        assertEquals(400, confirm(second, "replacement-password-1"));
        login(user.email(), PASSWORD);
    }

    @Test
    void repeatedRequestsForOneAddressStopSendingEmail() throws Exception {
        Student user = student("Limited");
        String usual = request(user.email());
        for (int i = 0; i < 4; i++) {
            assertEquals(usual, request(user.email()));
        }
        verify(emails, after(1500).times(3)).sendPasswordResetEmail(eq(user.email()), anyString());
    }
}
