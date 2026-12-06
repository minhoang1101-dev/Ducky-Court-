package com.ducky.booking.model;

import java.time.Instant;
import java.util.Map;

public record EmailVerification(
    String id, Instant expiresAt, Instant lastSentAt, int attempts, int sends) {
  public static EmailVerification from(Map<String, Object> row) {
    return new EmailVerification(
        (String) row.get("id"),
        Instant.parse((String) row.get("expiresAt")),
        Instant.parse((String) row.get("lastSentAt")),
        ((Number) row.get("attempts")).intValue(),
        ((Number) row.get("sends")).intValue());
  }

  public boolean expired(Instant now) {
    return !expiresAt.isAfter(now);
  }

  public boolean exhausted() {
    return attempts >= 5;
  }
}
