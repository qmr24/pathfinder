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
                <h2>Reset your PathFinder password</h2>
                <p><a href="%s">Choose a new password</a></p>
                <p>This link expires in 30 minutes. If you did not ask for it, you can ignore this email.</p>
                """.formatted(safeUrl);
        send(new ResendEmailRequest(fromEmail, List.of(recipientEmail),
                "Reset your PathFinder password", html));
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
                    <h2>Welcome to PathFinder!</h2>

                    <p>Your student application has been approved.</p>

                    <p>
                        Please use the button below to activate
                        your PathFinder account and create your password.
                    </p>

                    <p>
                        <a href="%s"
                           style="display:inline-block;
                                  padding:12px 20px;
                                  background-color:#2563eb;
                                  color:#ffffff;
                                  text-decoration:none;
                                  border-radius:6px;">
                            Activate My Account
                        </a>
                    </p>

                    <p>This activation link expires in 24 hours.</p>

                    <p>If you did not expect this email, you can ignore it.</p>

                    <p>PathFinder Team</p>
                </body>
                </html>
                """.formatted(safeActivationUrl);

        ResendEmailRequest request = new ResendEmailRequest(
                fromEmail,
                List.of(recipientEmail),
                "Your PathFinder Account Has Been Approved",
                html
        );

        send(request);
    }

    private void send(ResendEmailRequest request) {
        restClient.post()
                .uri("")
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .toBodilessEntity();
    }

    private record ResendEmailRequest(
            String from,
            List<String> to,
            String subject,
            String html
    ) {}
}
