package com.ducky.booking.model;

public record Ticket(String token) {
  public Ticket {
    if (token == null || !token.matches("[A-Za-z0-9_-]{43}"))
      throw new IllegalArgumentException("Invalid ticket token");
  }

  public String payload() {
    return "DUCKY:" + token;
  }
}
