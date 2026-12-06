package com.ducky.booking.model;

import com.ducky.booking.model.enums.WalletTransactionType;

public record WalletTransaction(
    WalletTransactionType type, long deltaBalance, long deltaReserved, String reference) {
  public WalletTransaction {
    if (reference == null || reference.isBlank())
      throw new IllegalArgumentException("Ledger reference required");
  }

  public long displayAmount() {
    return deltaBalance != 0 ? deltaBalance : deltaReserved;
  }
}
