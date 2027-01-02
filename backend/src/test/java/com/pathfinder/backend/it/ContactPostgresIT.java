package com.pathfinder.backend.it;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The contact form is open to visitors, but only with a CSRF token and valid input. */
class ContactPostgresIT extends PostgresIT {

    private static String message(String email, String text, String website) {
        return """
                {"fullName":"Visitor","email":"%s","subject":"Question","message":"%s","website":"%s"}"""
                .formatted(email, text, website);
    }

    @Test
    void aVisitorCanSendAMessage() throws Exception {
        send(post("/api/contact"), null, message("visitor@it.invalid", "When is the next test?", ""))
                .andExpect(status().isOk());
        verify(emails).sendContactMessage("team@it.invalid", "visitor@it.invalid", "Visitor",
                "Question", "When is the next test?");
    }

    @Test
    void aRequestWithoutATokenIsRefused() throws Exception {
        mvc.perform(post("/api/contact").contentType(MediaType.APPLICATION_JSON)
                        .content(message("visitor@it.invalid", "When is the next test?", "")))
                .andExpect(status().isForbidden());
        verifyNoInteractions(emails);
    }

    @Test
    void invalidInputAndTrappedSendersDeliverNothing() throws Exception {
        send(post("/api/contact"), null, message("not-an-address", "When is the next test?", ""))
                .andExpect(status().isBadRequest());
        send(post("/api/contact"), null, message("visitor@it.invalid", "short", ""))
                .andExpect(status().isBadRequest());
        send(post("/api/contact"), null, message("bot@it.invalid", "Buy this product now", "http://spam.invalid"))
                .andExpect(status().isOk());
        verifyNoInteractions(emails);
    }
}
