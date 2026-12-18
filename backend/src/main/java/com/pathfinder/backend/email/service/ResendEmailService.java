package com.pathfinder.backend.email.service;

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
            RestClient.Builder restClientBuilder,
            @Value("${resend.api-key}") String apiKey,
            @Value("${resend.from-email}") String fromEmail) {

        this.restClient = restClientBuilder
                .baseUrl(RESEND_API_URL)
                .build();

        this.apiKey = apiKey;
        this.fromEmail = fromEmail;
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
