package com.ducky.booking.model;

import com.ducky.booking.model.enums.Role;
import java.util.Map;

public record User(
    String id,
    String fullName,
    String email,
    String phone,
    Role role,
    boolean verified) {
  public static User from(Map<String, Object> row) {
    return new User(
        (String) row.get("id"),
        (String) row.get("fullName"),
        (String) row.get("email"),
        (String) row.get("phone"),
        Role.valueOf((String) row.get("role")),
        Boolean.TRUE.equals(row.get("verified")));
  }

  public String displayName() {
    String[] parts = fullName.trim().split("\\s+");
    return parts[parts.length - 1];
  }

  public boolean isAdmin() {
    return verified && role == Role.ADMIN;
  }
}
