package com.ducky.booking.security;

import java.security.SecureRandom;
import java.util.*;

public final class SecureTokenGenerator {
  private static final SecureRandom RANDOM = new SecureRandom();

  private SecureTokenGenerator() {}

  public static String token() {
    byte[] b = new byte[32];
    RANDOM.nextBytes(b);
    return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
  }

  public static String code() {
    return String.format("%06d", RANDOM.nextInt(1000000));
  }

  public static String id() {
    return UUID.randomUUID().toString();
  }
}
