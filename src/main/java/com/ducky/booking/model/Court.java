package com.ducky.booking.model;

import java.util.Map;

public record Court(String id, String code, String name) {
  public static Court from(Map<String, Object> row) {
    return new Court((String) row.get("id"), (String) row.get("code"), (String) row.get("name"));
  }

  public Map<String, Object> toMap() {
    return Map.of("id", id, "code", code, "name", name);
  }
}
