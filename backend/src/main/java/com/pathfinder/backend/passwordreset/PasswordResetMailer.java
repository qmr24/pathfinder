package com.pathfinder.backend.passwordreset;

import com.pathfinder.backend.email.service.ResendEmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/** Sends after commit on another thread, so response time does not reveal whether an account exists. */
@Configuration
@EnableAsync
public class PasswordResetMailer {
    private static final Logger logger = LoggerFactory.getLogger(PasswordResetMailer.class);

    private final ResendEmailService emailService;
    private final String frontendUrl;

    public PasswordResetMailer(ResendEmailService emailService,
            @Value("${pathfinder.frontend-url}") String frontendUrl) {
        this.emailService = emailService;
        this.frontendUrl = frontendUrl.replaceAll("/+$", "");
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void send(PasswordResetRequested event) {
        try {
            emailService.sendPasswordResetEmail(event.email(),
                    frontendUrl + "/reset-password?token=" + event.rawToken());
        } catch (RuntimeException exception) {
            logger.error("Failed to send a password reset email.", exception);
        }
    }
}
