package com.pathfinder.backend.email.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.HtmlUtils;

import java.util.List;

@Service
public class ResendEmailService {

    private static final String RESEND_API_URL =
            "https://api.resend.com/emails";

    private final RestClient restClient;
    private final String apiKey;
    private final String fromEmail;

    public ResendEmailService(
            RestClient.Builder restClientBuilder, String apiKey, String fromEmail) {
        this(restClientBuilder, apiKey, fromEmail, RESEND_API_URL);
    }

    /** The URL is configurable so tests can point at a local stand-in. */
    @Autowired
    public ResendEmailService(
            RestClient.Builder restClientBuilder,
            @Value("${resend.api-key}") String apiKey,
            @Value("${resend.from-email}") String fromEmail,
            @Value("${resend.api-url:" + RESEND_API_URL + "}") String apiUrl) {

        this.restClient = restClientBuilder
                .baseUrl(apiUrl)
                .build();

        this.apiKey = apiKey;
        this.fromEmail = fromEmail;
    }

    public void sendPasswordResetEmail(String recipientEmail, String resetUrl) {
        String safeUrl = HtmlUtils.htmlEscape(resetUrl);
        String html = """
                <h2>Reset your ELEV8 Circle password</h2>
                <p><a href="%s">Choose a new password</a></p>
                <p>This link expires in 30 minutes. If you did not ask for it, you can ignore this email.</p>
                """.formatted(safeUrl);
        send(new ResendEmailRequest(fromEmail, List.of(recipientEmail),
                "Reset your ELEV8 Circle password", html));
    }

    public void sendActivationEmail(
            String recipientEmail,
            String activationUrl) {

        String safeActivationUrl =
                HtmlUtils.htmlEscape(activationUrl);

        String html = """
                <!DOCTYPE html>
                <html>
                <body>
                    <h2>Welcome to ELEV8 Circle!</h2>

                    <p>Your student application has been approved.</p>

                    <p>
                        Please use the button below to activate
                        your ELEV8 Circle account and create your password.
                    </p>

                    <p>
                        <a href="%s"
                           style="display:inline-block;
                                  padding:12px 20px;
                                  background-color:#0a2a66;
                                  color:#ffffff;
                                  text-decoration:none;
                                  border-radius:6px;">
                            Activate My Account
                        </a>
                    </p>

                    <p>This activation link expires in 24 hours.</p>

                    <p>If you did not expect this email, you can ignore it.</p>

                    <p>ELEV8 Circle Team</p>
                </body>
                </html>
                """.formatted(safeActivationUrl);

        ResendEmailRequest request = new ResendEmailRequest(
                fromEmail,
                List.of(recipientEmail),
                "Your ELEV8 Circle Account Has Been Approved",
                html
        );

        send(request);
    }

    /** A contact form message. Everything the visitor typed is escaped before it is sent. */
    public void sendContactMessage(String recipientEmail, String senderEmail, String senderName,
            String subject, String message) {
        String html = """
                <p><strong>From:</strong> %s &lt;%s&gt;</p>
                <p><strong>Subject:</strong> %s</p>
                <p style="white-space:pre-wrap">%s</p>
                """.formatted(HtmlUtils.htmlEscape(senderName), HtmlUtils.htmlEscape(senderEmail),
                HtmlUtils.htmlEscape(subject), HtmlUtils.htmlEscape(message));
        send(new ContactEmailRequest(fromEmail, List.of(recipientEmail), senderEmail,
                "[Website contact] " + subject, html));
    }

    private void send(Object request) {
        restClient.post()
                .uri("")
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }

    /** Field names are those of the Resend API. */
    private record ContactEmailRequest(
            String from,
            List<String> to,
            String reply_to,
            String subject,
            String html
    ) {}

    private record ResendEmailRequest(
            String from,
            List<String> to,
            String subject,
            String html
    ) {}
}
