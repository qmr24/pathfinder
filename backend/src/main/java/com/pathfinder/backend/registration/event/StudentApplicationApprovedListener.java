
package com.pathfinder.backend.registration.event;

import com.pathfinder.backend.activation.service.ActivationTokenService;
import com.pathfinder.backend.email.service.ResendEmailService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class StudentApplicationApprovedListener {

    private static final Logger logger =
            LoggerFactory.getLogger(StudentApplicationApprovedListener.class);

    private final ActivationTokenService activationTokenService;
    private final ResendEmailService resendEmailService;
    private final String frontendUrl;

    public StudentApplicationApprovedListener(
            ActivationTokenService activationTokenService,
            ResendEmailService resendEmailService,
            @Value("${pathfinder.frontend-url}") String frontendUrl) {

        this.activationTokenService = activationTokenService;
        this.resendEmailService = resendEmailService;
        this.frontendUrl = frontendUrl;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleStudentApplicationApproved(
            StudentApplicationApprovedEvent event) {

        try {
            ActivationTokenService.GeneratedActivationToken token =
                    activationTokenService.createToken(event.studentId());

            String baseUrl = frontendUrl.replaceAll("/+$", "");

            String activationUrl =
                    UriComponentsBuilder
                            .fromUriString(baseUrl + "/activate")
                            .queryParam("token", token.rawToken())
                            .build()
                            .encode()
                            .toUriString();

            resendEmailService.sendActivationEmail(
                    event.studentEmail(),
                    activationUrl
            );

            logger.info(
                    "Activation email submitted for student ID: {}",
                    event.studentId()
            );

        } catch (RuntimeException exception) {

            logger.error(
                    "Failed to generate activation token or send activation email for student ID: {}",
                    event.studentId(),
                    exception
            );
        }
    }
}
