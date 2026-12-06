
package com.ducky.booking.integration.email;

import com.ducky.booking.config.AppConfig;
import com.ducky.booking.exception.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class BrevoEmailSender implements EmailSender {

    private static final Logger LOGGER =
            Logger.getLogger(BrevoEmailSender.class.getName());

    private static final String API_URL =
            "https://api.brevo.com/v3/smtp/email";

    private static final ObjectMapper JSON =
            new ObjectMapper();

    private final AppConfig config;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public BrevoEmailSender(AppConfig config) {
        this.config = config;
    }

    @Override
    public void sendVerification(String email, String code) {
        send(email, code, false);
    }

    @Override
    public void sendPasswordReset(String email, String code) {
        send(email, code, true);
    }

    private void send(String email, String code, boolean reset) {

        String apiKey = config.get("BREVO_API_KEY", "");
        String sender = config.get("BREVO_FROM", "");

        // Check Brevo environment variables
        if (apiKey.isBlank() || sender.isBlank()) {

            LOGGER.severe(
                    "BREVO_CONFIG_ERROR: Missing API key or sender."
            );

            throw new BusinessException(
                    "EMAIL_NOT_CONFIGURED",
                    "Chua cau hinh Brevo API.",
                    503
            );
        }

        try {

            // Prepare verification email
            Map<String, Object> payload = Map.of(
                    "sender", Map.of(
                            "name", "Ducky Court",
                            "email", sender
                    ),
                    "to", List.of(
                            Map.of("email", email)
                    ),
                    "subject",
                    reset ? "Ducky Court - Đặt lại mật khẩu" : "Ducky Court - Ma xac minh email",
                    "textContent",
                    (reset ? "Mã đặt lại mật khẩu của bạn: " : "Ma xac minh cua ban: ") + code
                            + "\nMa co hieu luc 10 phut."
                            + "\nKhong chia se ma nay."
            );

            String body = JSON.writeValueAsString(payload);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(API_URL))
                    .timeout(Duration.ofSeconds(20))
                    .header("api-key", apiKey)
                    .header("accept", "application/json")
                    .header("content-type", "application/json")
                    .POST(
                            HttpRequest.BodyPublishers.ofString(body)
                    )
                    .build();

            LOGGER.info(
                    "BREVO_REQUEST: Sending verification email."
            );

            HttpResponse<String> response = client.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            int status = response.statusCode();


if (status != 201) {
    // Provider error bodies may echo request content; never log them.
    LOGGER.warning("BREVO_API_ERROR: HTTP " + status);
}

            LOGGER.info(
                    "BREVO_RESPONSE: HTTP " + status
            );

            // Brevo accepted the email
            if (status == 201) {

                LOGGER.info(
                        "BREVO_SUCCESS: Verification email accepted."
                );

                return;
            }

            // Brevo rejected the request
            LOGGER.severe(
                    "BREVO_FAILED: HTTP " + status
                            + " - " + describeStatus(status)
            );

            throw new BusinessException(
                    "EMAIL_SEND_FAILED",
                    "Brevo khong chap nhan yeu cau gui OTP.",
                    503
            );

        } catch (BusinessException e) {

            throw e;

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            LOGGER.log(
                    Level.SEVERE,
                    "BREVO_INTERRUPTED: Email request interrupted.",
                    e
            );

            throw new BusinessException(
                    "EMAIL_SEND_FAILED",
                    "Khong the gui OTP qua Brevo.",
                    503
            );

        } catch (IOException e) {

            LOGGER.log(
                    Level.SEVERE,
                    "BREVO_NETWORK_ERROR: Could not communicate with Brevo.",
                    e
            );

            throw new BusinessException(
                    "EMAIL_SEND_FAILED",
                    "Khong the ket noi den Brevo.",
                    503
            );

        } catch (Exception e) {

            LOGGER.log(
                    Level.SEVERE,
                    "BREVO_UNEXPECTED_ERROR: "
                            + e.getClass().getSimpleName()
            );

            throw new BusinessException(
                    "EMAIL_SEND_FAILED",
                    "Khong the gui OTP qua Brevo.",
                    503
            );
        }
    }

    private static String describeStatus(int status) {

        return switch (status) {

            case 400 -> "Invalid request or sender";
            case 401 -> "Invalid or missing API key";
            case 403 -> "Access forbidden";
            case 404 -> "API endpoint not found";
            case 408 -> "Request timeout";
            case 429 -> "Rate limit exceeded";
            case 500 -> "Brevo internal server error";
            case 502 -> "Brevo bad gateway";
            case 503 -> "Brevo service unavailable";

            default -> "Unexpected API response";
        };
    }
}
