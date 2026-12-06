package com.ducky.booking.dto;

import com.ducky.booking.model.User;
import java.util.*;

public record SessionUser(User user) {
  public Map<String, Object> toMap() {
    Map<String, Object> out = new LinkedHashMap<>();
    out.put("id", user.id());
    out.put("fullName", user.fullName());
    out.put("displayName", user.displayName());
    out.put("email", user.email());
    out.put("phone", user.phone());
    out.put("role", user.role().name());
    out.put("verified", user.verified());
    return out;
  }
}
