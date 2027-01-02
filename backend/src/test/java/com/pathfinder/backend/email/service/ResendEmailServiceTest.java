package com.pathfinder.backend.email.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.POST;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;

class ResendEmailServiceTest {

    private MockRestServiceServer mockServer;
    private ResendEmailService emailService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();

        mockServer = MockRestServiceServer.bindTo(builder).build();

        emailService = new ResendEmailService(
                builder,
                "test-api-key",
                "onboarding@resend.dev"
        );
    }

    @Test
    void sendsActivationEmailSuccessfully() {

        mockServer.expect(requestTo("https://api.resend.com/emails"))
                .andExpect(method(POST))
                .andExpect(header(
                        "Authorization",
                        "Bearer test-api-key"
                ))
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(content().string(
                        containsString("student@example.com")
                ))
                .andExpect(content().string(
                        containsString("Your ELEV8 Circle Account Has Been Approved")
                ))
                .andExpect(content().string(
                        containsString("Activate My Account")
                ))
                .andRespond(withSuccess());

        emailService.sendActivationEmail(
                "student@example.com",
                "http://localhost:3000/activate?token=abc123"
        );

        mockServer.verify();
    }

    @Test
    void escapesActivationUrlBeforeAddingItToEmail() {

        mockServer.expect(requestTo("https://api.resend.com/emails"))
                .andExpect(content().string(
                        containsString("&amp;")
                ))
                .andRespond(withSuccess());

        emailService.sendActivationEmail(
                "student@example.com",
                "http://localhost:3000/activate?token=abc&source=email"
        );

        mockServer.verify();
    }

    @Test
    void contactMessageIsEscapedAndRepliesGoToTheSender() {
        mockServer.expect(requestTo("https://api.resend.com/emails"))
                .andExpect(content().string(containsString("\"reply_to\":\"visitor@example.com\"")))
                .andExpect(content().string(containsString("&lt;script&gt;")))
                .andExpect(content().string(not(containsString("<script>"))))
                .andRespond(withSuccess());

        emailService.sendContactMessage("team@example.com", "visitor@example.com",
                "Visitor", "Hello", "<script>alert(1)</script>");

        mockServer.verify();
    }

    @Test
    void throwsExceptionWhenResendApiFails() {

        mockServer.expect(requestTo("https://api.resend.com/emails"))
                .andRespond(withServerError());

        assertThrows(
                HttpServerErrorException.class,
                () -> emailService.sendActivationEmail(
                        "student@example.com",
                        "http://localhost:3000/activate?token=abc123"
                )
        );

        mockServer.verify();
    }
}
