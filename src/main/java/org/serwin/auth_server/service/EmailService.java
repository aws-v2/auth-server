package org.serwin.auth_server.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private static final String SENDY_URL = "https://usesendy.com/api/v1/emails";
    private static final String JSON_API = "application/vnd.api+json";

    @Value("${usesendy.api-key}")
    private String apiKey;

    // Must belong to a verified domain, e.g. "SERWIN <noreply@yourdomain.com>"
    @Value("${usesendy.from}")
    private String fromAddress;

    @Value("${app.frontend.url:http://localhost:5173}")
    private String frontendUrl;

    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    // ------------------------------------------------------------------
    // Public API
    // ------------------------------------------------------------------

    public void sendVerificationEmail(String toEmail, String verificationToken) {
        log.debug("Preparing verification email for: {}", toEmail);
        String verificationLink = frontendUrl + "/verify-email?token=" + verificationToken;
        String subject = "SERWIN - Email Verification Required";
        String htmlContent = getEmailVerificationTemplate(toEmail, verificationLink);
        // Stable key per token: a retry of the same verification email won't double-send
        sendUsesendyEmail(toEmail, subject, htmlContent, "verify-" + verificationToken);
    }

    public void sendPasswordResetEmail(String toEmail, String resetToken) {
        log.debug("Preparing password reset email for: {}", toEmail);
        String resetLink = frontendUrl + "/reset-password?token=" + resetToken;
        String subject = "SERWIN - Password Reset Request";
        String htmlContent = getPasswordResetTemplate(toEmail, resetLink);
        sendUsesendyEmail(toEmail, subject, htmlContent, "reset-" + resetToken);
    }

    /**
     * Generic send with a random idempotency key.
     */
    public String sendUsesendyEmail(String toEmail, String subject, String htmlContent) {
        return sendUsesendyEmail(toEmail, subject, htmlContent, UUID.randomUUID().toString());
    }

    /**
     * Queues an email via Sendy. Returns the job ID on success.
     */
    public String sendUsesendyEmail(String toEmail, String subject, String htmlContent, String idempotencyKey) {
        try {
            Map<String, Object> attributes = new LinkedHashMap<>();
            attributes.put("from", fromAddress);
            attributes.put("to", toEmail);
            attributes.put("subject", subject.replaceAll("[\\r\\n]+", " "));
            attributes.put("html", htmlContent);
            attributes.put("text", htmlToText(htmlContent));

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("type", "emails");
            data.put("attributes", attributes);

            String body = mapper.writeValueAsString(Map.of("data", data));
            return send(body, idempotencyKey);

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to send email to: {} - Subject: {}", toEmail, subject, e);
            throw new RuntimeException("Failed to send email: " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------
    // Sendy transport
    // ------------------------------------------------------------------

    private String send(String body, String idempotencyKey) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(SENDY_URL))
                .timeout(Duration.ofSeconds(30))
                .header("Authorization", "Bearer " + apiKey)
                .header("Idempotency-Key", idempotencyKey)
                .header("Accept", JSON_API)
                .header("Content-Type", JSON_API)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response =
                httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        int status = response.statusCode();

        if (status == 202) {
            JsonNode json = mapper.readTree(response.body());
            String jobId = json.path("data").path("id").asText();
            log.info("Email queued with Sendy, job id={}", jobId);
            return jobId;
        }

        if (status == 409 && response.body().contains("recipient_delivery_delayed")) {
            // No job created, no credit used. Submit again later.
            log.warn("Sendy: recipient delivery delayed, try again later. {}", response.body());
            throw new IllegalStateException("recipient_delivery_delayed");
        }

        log.error("Sendy error {}: {}", status, response.body());
        throw new RuntimeException("Sendy returned HTTP " + status + ": " + response.body());
    }

    /**
     * Crude plain-text fallback: drops <style>/<head> blocks, turns links into "text (url)",
     * strips remaining tags.
     */
    private String htmlToText(String html) {
        return html
                .replaceAll("(?is)<(head|style)[^>]*>.*?</\\1>", "")
                .replaceAll("(?is)<a[^>]*href=\"([^\"]*)\"[^>]*>(.*?)</a>", "$2 ($1)")
                .replaceAll("(?i)</(p|div|h1)>", "\n")
                .replaceAll("<[^>]+>", "")
                .replace("&copy;", "(c)")
                .replaceAll("[ \\t]+", " ")
                .replaceAll("\\n\\s*\\n+", "\n\n")
                .trim();
    }

    // ------------------------------------------------------------------
    // HTML templates (unchanged)
    // ------------------------------------------------------------------

    private String getEmailVerificationTemplate(String email, String verificationLink) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
            </head>
            <body style="background-color: #f3f4f6; font-family: 'Courier New', Courier, monospace; margin: 0; padding: 40px 20px; color: #000000;">
                <div style="max-width: 600px; margin: 0 auto; background-color: #ffffff; border: 4px solid #000000; box-shadow: 12px 12px 0px 0px #000000; padding: 40px;">
                    <div style="text-align: center; border-bottom: 4px solid #000000; padding-bottom: 20px; margin-bottom: 30px;">
                        <h1 style="font-size: 48px; margin: 0; text-transform: uppercase; font-weight: 900; letter-spacing: -2px; font-family: 'Impact', sans-serif;">SERWIN</h1>
                    </div>
                    <div style="font-size: 16px; line-height: 1.5; margin-bottom: 30px;">
                        <p style="font-weight: bold; font-size: 18px; margin: 0 0 20px 0;">[ ACTION REQUIRED: EMAIL VERIFICATION ]</p>
                        <p style="margin: 0 0 20px 0;">Welcome to the SERWIN Cloud Platform. To complete your registration and activate your account, please verify your email address.</p>
                        <p style="margin: 0 0 20px 0;">Account registered: <span style="background-color: #000000; color: #ffffff; padding: 2px 4px;">%s</span></p>
                    </div>
                    <div style="text-align: center; margin: 40px 0;">
                        <a href="%s" style="background-color: #000000; color: #ffffff !important; padding: 20px 40px; text-decoration: none; font-weight: bold; font-size: 20px; display: inline-block; border: none;">VERIFY_EMAIL</a>
                    </div>
                    <div style="border-top: 2px solid #eeeeee; padding-top: 20px; font-size: 12px; opacity: 0.6; margin-bottom: 30px;">
                        <p style="margin: 0;">If you did not initiate this registration, please disregard this transmission. Unauthorized access attempts are logged.</p>
                    </div>
                    <div style="text-align: center; font-size: 10px; color: #666666; margin-top: 50px; text-transform: uppercase; letter-spacing: 2px;">
                        &copy; 2026 SERWIN CLOUD TECHNOLOGIES // TERMINAL SECURITY DIVISION
                    </div>
                </div>
            </body>
            </html>
            """.formatted(email, verificationLink);
    }

    private String getPasswordResetTemplate(String email, String resetLink) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
            </head>
            <body style="background-color: #f3f4f6; font-family: 'Courier New', Courier, monospace; margin: 0; padding: 40px 20px; color: #000000;">
                <div style="max-width: 600px; margin: 0 auto; background-color: #ffffff; border: 4px solid #000000; box-shadow: 12px 12px 0px 0px #000000; padding: 40px;">
                    <div style="text-align: center; border-bottom: 4px solid #000000; padding-bottom: 20px; margin-bottom: 30px;">
                        <h1 style="font-size: 48px; margin: 0; text-transform: uppercase; font-weight: 900; letter-spacing: -2px; font-family: 'Impact', sans-serif;">SERWIN</h1>
                    </div>
                    <div style="font-size: 16px; line-height: 1.5; margin-bottom: 30px;">
                        <p style="font-weight: bold; font-size: 18px; margin: 0 0 20px 0;">[ ACTION REQUIRED: PASSWORD RESET ]</p>
                        <p style="margin: 0 0 20px 0;">We received a request to access your account credentials. If this was you, please use the secure terminal link below to reset your password.</p>
                        <p style="margin: 0 0 20px 0;">This request was initiated for: <span style="background-color: #000000; color: #ffffff; padding: 2px 4px;">%s</span></p>
                    </div>
                    <div style="text-align: center; margin: 40px 0;">
                        <a href="%s" style="background-color: #000000; color: #ffffff !important; padding: 20px 40px; text-decoration: none; font-weight: bold; font-size: 20px; display: inline-block; border: none;">RESET_CREDENTIALS</a>
                    </div>
                    <div style="border-top: 2px solid #eeeeee; padding-top: 20px; font-size: 12px; opacity: 0.6; margin-bottom: 30px;">
                        <p style="margin: 0;">If you didn't request this, you can safely ignore this transmission. This link will expire in 2 hours for security reasons.</p>
                    </div>
                    <div style="text-align: center; font-size: 10px; color: #666666; margin-top: 50px; text-transform: uppercase; letter-spacing: 2px;">
                        &copy; 2026 SERWIN CLOUD TECHNOLOGIES // TERMINAL SECURITY DIVISION
                    </div>
                </div>
            </body>
            </html>
            """.formatted(email, resetLink);
    }
}