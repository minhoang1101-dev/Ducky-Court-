package com.ducky.booking.service;

import com.ducky.booking.dao.*;
import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.security.SecureTokenGenerator;
import com.ducky.booking.validation.WalletValidator;
import java.util.*;

public final class WithdrawalService extends ServiceSupport {
  private final JdbcTransactionManager tx;
  private final WithdrawalRequestDao dao = new WithdrawalRequestDao();
  private final WalletDao wallets = new WalletDao();
  private final WalletTransactionDao ledger = new WalletTransactionDao();

  public WithdrawalService(JdbcTransactionManager tx) {
    this.tx = tx;
  }

  public Map<String, Object> create(String uid, Map<String, Object> input) {
    long amount = WalletValidator.amount(input.get("amount"));
    String bank = text(input, "bankCode"),
        number = text(input, "accountNumber"),
        name = text(input, "accountName"),
        key = key(input);
    WalletValidator.recipient(bank, number, name);
    return tx.transaction(
        c -> {
          requireUser(c, uid);
          Map<String, Object> w = found(wallets.get(c, uid, true));
          Map<String, Object> previous = dao.byKey(c, uid, key);
          if (previous != null) {
            if (num(previous, "amount") != amount
                || !number.equals(previous.get("accountNumber"))
                || !name.equals(previous.get("accountName"))
                || !bank.equals(previous.get("bankCode")))
              throw new BusinessException("Mã yêu cầu đã được dùng cho giao dịch khác.");
            return previous;
          }
          if (num(w, "available") < amount)
            throw new BusinessException(
                "INSUFFICIENT_BALANCE", "Số tiền rút vượt số dư khả dụng.", 409);
          String id = SecureTokenGenerator.id();
          dao.create(c, id, uid, amount, bank, number, name, key);
          Map<String, Object> request = dao.find(c, id, false);
          wallets.change(c, uid, 0, amount);
          ledger.add(
              c,
              uid,
              "WITHDRAWAL_RESERVE",
              "Khóa tiền chờ rút",
              0,
              amount,
              String.valueOf(request.get("code")),
              uid,
              null,
              null);
          return request;
        });
  }

  public List<Map<String, Object>> listAll() {
    return tx.read(c -> dao.list(c, null));
  }

  public Map<String, Object> process(String admin, String id, boolean approve, String reason) {
    if (!approve && (reason == null || reason.isBlank()))
      throw new BusinessException("Vui lòng nhập lý do từ chối.");
    if (reason != null && reason.length() > 1000) throw new BusinessException("Lý do quá dài.");
    return tx.transaction(
        c -> {
          requireAdmin(c, admin);
          Map<String, Object> w = found(dao.find(c, id, true));
          if (!com.ducky.booking.model.WithdrawalRequest.from(w).pending()) {
            if (!(approve ? "COMPLETED" : "REJECTED").equals(w.get("status")))
              throw new BusinessException("Yêu cầu đã được xử lý theo hướng khác.");
            return w;
          }
          String uid = String.valueOf(w.get("accountId"));
          found(wallets.get(c, uid, true));
          long amount = num(w, "amount");
          wallets.change(c, uid, approve ? -amount : 0, -amount);
          ledger.add(
              c,
              uid,
              approve ? "WITHDRAWAL_COMPLETE" : "WITHDRAWAL_RELEASE",
              approve ? "Hoàn tất rút tiền" : "Giải khóa tiền chờ rút",
              approve ? -amount : 0,
              -amount,
              String.valueOf(w.get("code")),
              admin,
              reason,
              null);
          dao.process(c, id, admin, approve, reason);
          return dao.find(c, id, false);
        });
  }
}
