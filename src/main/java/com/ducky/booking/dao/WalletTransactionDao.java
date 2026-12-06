package com.ducky.booking.dao;

import com.ducky.booking.security.SecureTokenGenerator;
import java.sql.*;
import java.util.*;

public final class WalletTransactionDao {
  public List<Map<String, Object>> list(Connection c, String uid) throws SQLException {
    return Sql.list(
        c,
        "SELECT id,type,label,amount,delta_balance,delta_reserved,reference,created_at,reason FROM"
            + " wallet_transactions WHERE account_id=? ORDER BY created_at DESC LIMIT 500",
        uid);
  }

  public Map<String, Object> byKey(Connection c, String key) throws SQLException {
    return Sql.one(c, "SELECT * FROM wallet_transactions WHERE request_key=?", key);
  }

  public void add(
      Connection c,
      String uid,
      String type,
      String label,
      long delta,
      long reserved,
      String reference,
      String actor,
      String reason,
      String key)
      throws SQLException {
    com.ducky.booking.model.WalletTransaction entry =
        new com.ducky.booking.model.WalletTransaction(
            com.ducky.booking.model.enums.WalletTransactionType.valueOf(type),
            delta,
            reserved,
            reference);
    Sql.update(
        c,
        "INSERT INTO"
            + " wallet_transactions(id,account_id,type,label,amount,delta_balance,delta_reserved,reference,actor_id,reason,request_key)"
            + " VALUES(?,?,?,?,?,?,?,?,?,?,?)",
        SecureTokenGenerator.id(),
        uid,
        entry.type().name(),
        label,
        entry.displayAmount(),
        entry.deltaBalance(),
        entry.deltaReserved(),
        entry.reference(),
        actor,
        reason,
        key);
  }
}
