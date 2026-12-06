package com.ducky.booking.integration.email;

import com.ducky.booking.exception.BusinessException;

/** Optional SMTP fallback; both attempts use the same OTP, never generate a second code. */
public final class FallbackEmailSender implements EmailSender {
  private final EmailSender primary, fallback;

  public FallbackEmailSender(EmailSender primary, EmailSender fallback) {
    this.primary = primary;
    this.fallback = fallback;
  }

  public void sendVerification(String email, String code) {
    try {
      primary.sendVerification(email, code);
    } catch (BusinessException unavailable) {
      fallback.sendVerification(email, code);
    }
  }

  public void sendPasswordReset(String email, String code) {
    try {
      primary.sendPasswordReset(email, code);
    } catch (BusinessException unavailable) {
      fallback.sendPasswordReset(email, code);
    }
  }
}
