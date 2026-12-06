package com.ducky.booking.integration.email;

@FunctionalInterface
public interface EmailSender {
  void sendVerification(String email, String code);

  default void sendPasswordReset(String email, String code) {
    sendVerification(email, code);
  }
}
