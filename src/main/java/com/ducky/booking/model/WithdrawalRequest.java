package com.ducky.booking.model;

import com.ducky.booking.model.enums.WithdrawalStatus;
import java.util.Map;

public record WithdrawalRequest(String id, long amount, WithdrawalStatus status) {
  public static WithdrawalRequest from(Map<String, Object> row) {
    return new WithdrawalRequest(
        (String) row.get("id"),
        ((Number) row.get("amount")).longValue(),
        WithdrawalStatus.valueOf((String) row.get("status")));
  }

  public boolean pending() {
    return status == WithdrawalStatus.PENDING;
  }
}
