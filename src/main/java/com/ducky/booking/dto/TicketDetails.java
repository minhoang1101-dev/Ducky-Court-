package com.ducky.booking.dto;

import com.ducky.booking.model.Ticket;
import java.util.*;

public record TicketDetails(Map<String, Object> booking, Ticket ticket) {
  public Map<String, Object> toMap() {
    Map<String, Object> out = new LinkedHashMap<>(booking);
    out.remove("requestKey");
    out.put("token", ticket.payload());
    out.put("code", "VE-" + out.get("publicId"));
    return out;
  }
}
