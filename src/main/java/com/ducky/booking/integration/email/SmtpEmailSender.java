package com.ducky.booking.integration.email;

import com.ducky.booking.config.AppConfig;
import com.ducky.booking.exception.BusinessException;
import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.util.*;

public final class SmtpEmailSender implements EmailSender {
  private final AppConfig config;

  public SmtpEmailSender(AppConfig config) {
    this.config = config;
  }

  public void sendVerification(String email, String code) {
    send(email, code, false);
  }

  @Override
  public void sendPasswordReset(String email, String code) {
    send(email, code, true);
  }

  private void send(String email, String code, boolean reset) {
    String host = config.get("SMTP_HOST", ""), from = config.get("SMTP_FROM", "");
    if (host.isBlank() || from.isBlank())
      throw new BusinessException("EMAIL_NOT_CONFIGURED", "Chưa cấu hình máy chủ gửi email.", 503);
    Properties p = new Properties();
    p.setProperty("mail.smtp.host", host);
    p.setProperty("mail.smtp.port", config.get("SMTP_PORT", "587"));
    p.setProperty("mail.smtp.starttls.enable", config.get("SMTP_STARTTLS", "true"));
    p.setProperty("mail.smtp.starttls.required", config.get("SMTP_STARTTLS", "true"));
    p.setProperty("mail.smtp.ssl.enable", config.get("SMTP_SSL", "false"));
    p.setProperty("mail.smtp.connectiontimeout", "10000");
    p.setProperty("mail.smtp.timeout", "10000");
    p.setProperty("mail.smtp.writetimeout", "10000");
    String username = config.get("SMTP_USER", ""), password = config.get("SMTP_PASSWORD", "");
    p.setProperty("mail.smtp.auth", String.valueOf(!username.isBlank()));
    Session session =
        Session.getInstance(
            p,
            new Authenticator() {
              protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
              }
            });
    try {
      MimeMessage message = new MimeMessage(session);
      message.setFrom(new InternetAddress(from));
      message.setRecipient(Message.RecipientType.TO, new InternetAddress(email));
      message.setSubject(reset ? "Ducky Court - Đặt lại mật khẩu" : "Ducky Court - Mã xác minh email", "UTF-8");
      message.setText(
          (reset ? "Mã đặt lại mật khẩu của bạn: " : "Mã xác minh của bạn: ")
              + code
              + "\nMã có hiệu lực 10 phút. Không chia sẻ mã này với người khác.",
          "UTF-8");
      try (var template = getClass().getResourceAsStream("/email/verification-email.html")) {
        if (template != null && !reset) {
          String html = new String(template.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
          message.setContent(html.replace("{{CODE}}", code), "text/html; charset=UTF-8");
        }
      }
      Transport.send(message);
    } catch (MessagingException | java.io.IOException e) {
      throw new BusinessException(
          "EMAIL_SEND_FAILED", "Chưa gửi được email. Vui lòng thử lại hoặc liên hệ quản trị.", 503);
    }
  }
}
