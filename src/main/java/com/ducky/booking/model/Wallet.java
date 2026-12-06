package com.ducky.booking.model;

import java.util.Map;

public record Wallet(long balance, long reserved) {
  public Wallet {
    if (balance < 0 || reserved < 0 || reserved > balance)
      throw new IllegalArgumentException("Invalid wallet balance");
  }

  public long available() {
    return balance - reserved;
  }

  public static Wallet from(Map<String, Object> row) {
    return new Wallet(
        ((Number) row.get("balance")).longValue(), ((Number) row.get("reserved")).longValue());
  }
}
