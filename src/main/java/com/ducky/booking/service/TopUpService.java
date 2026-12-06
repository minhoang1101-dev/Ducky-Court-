package com.ducky.booking.service;

import com.ducky.booking.config.AppConfig;
import com.ducky.booking.dao.*;
import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.integration.qr.BankTransferQrBuilder;
import com.ducky.booking.security.SecureTokenGenerator;
import com.ducky.booking.util.MoneyUtil;
import java.time.*;
import java.util.*;

public final class TopUpService extends ServiceSupport {
  private final JdbcTransactionManager tx;
  private final AppConfig config;
  private final TopUpRequestDao dao = new TopUpRequestDao();
  private final WalletDao wallets = new WalletDao();
  private final WalletTransactionDao ledger = new WalletTransactionDao();
  private final BankTransferQrBuilder qr;

  public TopUpService(JdbcTransactionManager tx, AppConfig config) {
    this.tx = tx;
    this.config = config;
    qr = new BankTransferQrBuilder(config);
  }

  public Map<String, Object> create(String uid, long amount) {
    return create(uid, amount, null);
  }

  public Map<String, Object> create(String uid, long amount, String key) {
    MoneyUtil.parse(amount);
    if (key != null && key.length() > 120) throw new BusinessException("Mã yêu cầu quá dài.");
    if (!qr.configured())
      throw new BusinessException("BANK_NOT_CONFIGURED", "Chưa cấu hình ngân hàng nhận tiền.", 503);
    return tx.transaction(
        c -> {
          requireUser(c, uid);
          dao.cleanup(c);
          found(wallets.get(c, uid, true));
          Map<String, Object> previous = dao.byKey(c, uid, key);
          if (previous != null) {
            if (num(previous, "amount") != amount)
              throw new BusinessException("Mã yêu cầu đã dùng cho số tiền khác.");
            return decorate(previous);
          }
          String id = SecureTokenGenerator.id();
          dao.create(c, id, uid, amount, key);
          return decorate(dao.find(c, id, false));
        });
  }

  public Map<String, Object> report(String uid, String id) {
    return tx.transaction(
        c -> {
          requireUser(c, uid);
          dao.cleanup(c);
          Map<String, Object> t = owned(dao.find(c, id, true), uid);
          if ("PENDING".equals(t.get("status"))) dao.report(c, id);
          return decorate(dao.find(c, id, false));
        });
  }

  public List<Map<String, Object>> listAll() {
    return tx.transaction(
        c -> {
          dao.cleanup(c);
          return dao.list(c, null).stream().map(this::decorate).toList();
        });
  }

  public Map<String, Object> approve(String admin, String id) {
    return tx.transaction(
        c -> {
          requireAdmin(c, admin);
          Map<String, Object> t = found(dao.find(c, id, true));
          if (com.ducky.booking.model.TopUpRequest.from(t).processed()) return decorate(t);
          if (com.ducky.booking.model.TopUpRequest.from(t).expired(Instant.now()))
            throw new BusinessException(
                "TOPUP_EXPIRED",
                "Yêu cầu đã hết hạn. Đối chiếu riêng khoản chuyển đến muộn bằng điều chỉnh có lý"
                    + " do.",
                409);
          String uid = String.valueOf(t.get("accountId"));
          found(wallets.get(c, uid, true));
          if (com.ducky.booking.model.TopUpRequest.from(t).expired(Instant.now()))
            throw new BusinessException("TOPUP_EXPIRED", "Yêu cầu nạp đã hết hạn.", 409);
          long amount = num(t, "amount");
          wallets.change(c, uid, amount, 0);
          ledger.add(
              c,
              uid,
              "TOPUP_CREDIT",
              "Nạp tiền vào ví",
              amount,
              0,
              String.valueOf(t.get("code")),
              admin,
              "Admin xác nhận tiền thực nhận",
              null);
          dao.approve(c, id, admin);
          return decorate(dao.find(c, id, false));
        });
  }

  public Map<String, Object> decorate(Map<String, Object> t) {
    Map<String, Object> out = new LinkedHashMap<>(t);
    out.put("bankConfigured", qr.configured());
    out.put("bankBin", config.get("BANK_BIN", ""));
    out.put("bankName", config.get("BANK_LABEL", config.get("BANK_BIN", "")));
    out.put("accountNumber", config.get("BANK_ACCOUNT", ""));
    out.put("accountName", config.get("BANK_NAME", ""));
    out.put(
        "qrPayload",
        qr.configured() && "PENDING".equals(t.get("status"))
            ? qr.build(num(t, "amount"), String.valueOf(t.get("code")))
            : null);
    out.remove("requestKey");
    return out;
  }

  public void cleanup() {
    tx.transaction(
        c -> {
          dao.cleanup(c);
          return null;
        });
  }
}
