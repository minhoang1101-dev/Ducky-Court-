package com.ducky.booking.service;

import com.ducky.booking.dao.*;
import com.ducky.booking.exception.BusinessException;
import java.util.*;

public final class WalletService extends ServiceSupport {
  private final JdbcTransactionManager tx;
  private final WalletDao wallets = new WalletDao();
  private final WalletTransactionDao ledger = new WalletTransactionDao();
  private final TopUpRequestDao topups = new TopUpRequestDao();
  private final WithdrawalRequestDao withdrawals = new WithdrawalRequestDao();
  private final TopUpService topupService;

  public WalletService(JdbcTransactionManager tx, TopUpService topupService) {
    this.tx = tx;
    this.topupService = topupService;
  }

  public Map<String, Object> get(String uid) {
    return tx.transaction(
        c -> {
          requireUser(c, uid);
          topups.cleanup(c);
          Map<String, Object> w = found(wallets.get(c, uid, false));
          w.put("transactions", ledger.list(c, uid));
          w.put("topups", topups.list(c, uid).stream().map(topupService::decorate).toList());
          w.put("withdrawals", withdrawals.list(c, uid));
          return w;
        });
  }

  public Map<String, Object> adjust(
      String admin, String uid, long delta, String reason, String key) {
    if (delta == 0
        || delta > 1000000000L
        || delta < -1000000000L
        || reason == null
        || reason.isBlank()
        || reason.length() > 1000
        || key == null
        || key.isBlank()
        || key.length() > 120)
      throw new BusinessException("Nhập số tiền hợp lệ, lý do và mã yêu cầu điều chỉnh.");
    return tx.transaction(
        c -> {
          requireAdmin(c, admin);
          Map<String, Object> w = found(wallets.get(c, uid, true));
          String scopedKey = "ADJUST:" + admin + ":" + key;
          Map<String, Object> previous = ledger.byKey(c, scopedKey);
          if (previous != null) {
            if (!uid.equals(previous.get("accountId"))
                || num(previous, "deltaBalance") != delta
                || !reason.equals(previous.get("reason")))
              throw new BusinessException("Mã yêu cầu đã được dùng cho điều chỉnh khác.");
            return w;
          }
          if (delta < 0 && num(w, "available") < -delta)
            throw new BusinessException(
                "Không thể trừ vào khoản tiền đang khóa hoặc làm số dư âm.");
          wallets.change(c, uid, delta, 0);
          ledger.add(
              c,
              uid,
              "ADJUSTMENT",
              "Điều chỉnh số dư",
              delta,
              0,
              scopedKey,
              admin,
              reason,
              scopedKey);
          return wallets.get(c, uid, false);
        });
  }
}
