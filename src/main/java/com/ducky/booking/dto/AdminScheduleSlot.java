package com.ducky.booking.dto;

import java.util.*;

public record AdminScheduleSlot(PublicScheduleSlot slot, Map<String, Object> booking) {
  public Map<String, Object> toMap() {
    Map<String, Object> out = new LinkedHashMap<>(slot.toMap());
    for (String key : List.of("bookingId", "fullName", "email", "phone"))
      if (booking.containsKey(key)) out.put(key, booking.get(key));
    return out;
  }
}
