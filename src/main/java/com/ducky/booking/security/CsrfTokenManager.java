package com.ducky.booking.security;

import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public final class CsrfTokenManager {
  private CsrfTokenManager() {}

  public static String ensure(HttpSession session) {
    synchronized (session) {
      Object current = session.getAttribute("csrfToken");
      if (current instanceof String value && !value.isBlank()) return value;
      return rotate(session);
    }
  }

  public static String rotate(HttpSession session) {
    String token = SecureTokenGenerator.token();
    session.setAttribute("csrfToken", token);
    return token;
  }

  public static boolean matches(String expected, String actual) {
    return expected != null
        && actual != null
        && actual.length() <= 128
        && MessageDigest.isEqual(
            expected.getBytes(StandardCharsets.UTF_8), actual.getBytes(StandardCharsets.UTF_8));
  }
}
