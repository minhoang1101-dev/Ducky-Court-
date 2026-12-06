package com.ducky.booking.model;

import com.ducky.booking.model.enums.BookingStatus;
import java.time.Instant;
import java.util.Map;

public record Booking(
    String id, String accountId, BookingStatus status, long total, Instant expiresAt) {
  public static Booking from(Map<String, Object> row) {
    return new Booking(
        (String) row.get("id"),
        (String) row.get("accountId"),
        BookingStatus.valueOf((String) row.get("status")),
        ((Number) row.get("total")).longValue(),
        Instant.parse((String) row.get("expiresAt")));
  }

  public boolean paid() {
    return status == BookingStatus.PAID;
  }

  public boolean payableAt(Instant now) {
    return status == BookingStatus.PENDING && expiresAt.isAfter(now);
  }
}
