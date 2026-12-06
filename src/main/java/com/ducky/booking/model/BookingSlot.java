package com.ducky.booking.model;

import java.time.LocalDate;

public record BookingSlot(String courtId, LocalDate playDate, int startHour) {
  public BookingSlot {
    if (courtId == null
        || courtId.isBlank()
        || playDate == null
        || startHour < 6
        || startHour >= 21) throw new IllegalArgumentException("Invalid court hour");
  }
}
