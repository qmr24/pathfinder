package com.pathfinder.backend.contact;

import com.pathfinder.backend.email.service.ResendEmailService;
import com.pathfinder.backend.exception.ServiceNotConfiguredException;
import com.pathfinder.backend.exception.TooManyAttemptsException;
import com.pathfinder.backend.security.AttemptLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Locale;

@Service
public class ContactService {
    static final int PER_SENDER_PER_HOUR = 3;
    /** Caps what the organisation can receive even when visitor addresses are unknown. */
    static final int ALL_SENDERS_PER_HOUR = 30;

    private final ResendEmailService emails;
    private final AttemptLimiter limiter;
    private final String recipient;

    public ContactService(ResendEmailService emails, AttemptLimiter limiter,
            @Value("${pathfinder.contact-recipient-email:}") String recipient) {
        this.emails = emails;
        this.limiter = limiter;
        this.recipient = recipient.trim();
    }

    public void send(String fullName, String email, String subject, String message) {
        if (recipient.isEmpty()) {
            throw new ServiceNotConfiguredException(
                    "The contact form is not set up yet. Please try again later.");
        }
        String sender = email.trim().toLowerCase(Locale.ROOT);
        Duration hour = Duration.ofHours(1);
        if (!limiter.tryAcquire("contact:sender|" + sender, PER_SENDER_PER_HOUR, hour)
                || !limiter.tryAcquire("contact:all", ALL_SENDERS_PER_HOUR, hour)) {
            throw new TooManyAttemptsException("Too many messages. Please try again later.");
        }
        emails.sendContactMessage(recipient, sender, oneLine(fullName), oneLine(subject), message.trim());
    }

    private static String oneLine(String value) {
        return value.replaceAll("\\p{Cntrl}+", " ").trim();
    }
}
