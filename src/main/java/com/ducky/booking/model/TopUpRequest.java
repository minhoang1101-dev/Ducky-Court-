package com.ducky.booking.model;

import com.ducky.booking.model.enums.TopUpStatus;
import java.time.Instant;
import java.util.Map;

public record TopUpRequest(String id, long amount, TopUpStatus status, Instant expiresAt) {
  public static TopUpRequest from(Map<String, Object> row) {
    return new TopUpRequest(
        (String) row.get("id"),
        ((Number) row.get("amount")).longValue(),
        TopUpStatus.valueOf((String) row.get("status")),
        Instant.parse((String) row.get("expiresAt")));
  }

  public boolean processed() {
    return status == TopUpStatus.PROCESSED;
  }

  public boolean expired(Instant now) {
    return !expiresAt.isAfter(now);
  }
}
