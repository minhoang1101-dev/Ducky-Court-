package com.ducky.booking.integration;

import static org.junit.jupiter.api.Assertions.*;
import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.integration.email.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class FallbackEmailSenderTest {
  @Test
  void fallbackUsesSameResetCodeAndPurpose() {
    AtomicReference<String> received = new AtomicReference<>();
    EmailSender fallback = new EmailSender() {
      public void sendVerification(String email, String code) { fail("Wrong OTP purpose"); }
      public void sendPasswordReset(String email, String code) { received.set(code); }
    };
    EmailSender primary = (email, code) -> { throw new BusinessException("EMAIL_SEND_FAILED", "Unavailable", 503); };
    new FallbackEmailSender(primary, fallback).sendPasswordReset("user@example.com", "123456");
    assertEquals("123456", received.get());
  }
}
