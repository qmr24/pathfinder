package com.pathfinder.backend.contact;

import com.pathfinder.backend.email.service.ResendEmailService;
import com.pathfinder.backend.exception.ServiceNotConfiguredException;
import com.pathfinder.backend.exception.TooManyAttemptsException;
import com.pathfinder.backend.security.AttemptLimiter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class ContactServiceTest {
    private final ResendEmailService emails = mock(ResendEmailService.class);

    private ContactService service(String recipient) {
        return new ContactService(emails, new AttemptLimiter(), recipient);
    }

    @Test
    void refusesWhenNoRecipientIsConfigured() {
        assertThrows(ServiceNotConfiguredException.class,
                () -> service("  ").send("A", "a@example.com", "Hi", "A long enough message"));
        verifyNoInteractions(emails);
    }

    @Test
    void stripsLineBreaksFromTheHeaderFields() {
        service("team@example.com").send("A\r\nB", "A@Example.com", "Hi\nthere", "A long enough message");
        verify(emails).sendContactMessage("team@example.com", "a@example.com", "A B", "Hi there",
                "A long enough message");
    }

    @Test
    void limitsEachSender() {
        ContactService service = service("team@example.com");
        for (int i = 0; i < ContactService.PER_SENDER_PER_HOUR; i++) {
            service.send("A", "a@example.com", "Hi", "A long enough message");
        }
        assertThrows(TooManyAttemptsException.class,
                () -> service.send("A", "a@example.com", "Hi", "A long enough message"));
        verify(emails, times(ContactService.PER_SENDER_PER_HOUR))
                .sendContactMessage(any(), any(), any(), any(), any());
    }
}
