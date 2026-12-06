package com.ducky.booking.dto;

import com.ducky.booking.model.enums.SlotStatus;
import java.util.Map;

public record PublicScheduleSlot(String courtId, int startHour, SlotStatus status) {
  public Map<String, Object> toMap() {
    return Map.of("courtId", courtId, "startHour", startHour, "status", status.name());
  }
}
