package com.ducky.booking.dao;

import java.sql.*;
import java.util.*;

public final class WithdrawalRequestDao {
  private static final String SELECT =
      "SELECT w.*,u.full_name,u.email FROM withdrawal_requests w JOIN users u ON u.id=w.account_id"
          + " ";

  public Map<String, Object> find(Connection c, String id, boolean lock) throws SQLException {
    return Sql.one(c, SELECT + "WHERE w.id=?" + (lock ? " FOR UPDATE OF w" : ""), id);
  }

  public Map<String, Object> byKey(Connection c, String uid, String key) throws SQLException {
    return key == null
        ? null
        : Sql.one(c, SELECT + "WHERE w.account_id=? AND w.request_key=?", uid, key);
  }

  public List<Map<String, Object>> list(Connection c, String uid) throws SQLException {
    return uid == null
        ? Sql.list(c, SELECT + "ORDER BY w.created_at DESC LIMIT 500")
        : Sql.list(c, SELECT + "WHERE w.account_id=? ORDER BY w.created_at DESC", uid);
  }

  public void create(
      Connection c,
      String id,
      String uid,
      long amount,
      String bank,
      String number,
      String name,
      String key)
      throws SQLException {
    Sql.update(
        c,
        "INSERT INTO"
            + " withdrawal_requests(id,code,account_id,amount,bank_code,account_number,account_name,request_key)"
            + " VALUES(?,?,?,?,?,?,?,?)",
        id,
        "RT" + id.replace("-", "").substring(0, 16).toUpperCase(),
        uid,
        amount,
        bank,
        number,
        name,
        key);
  }

  public void process(Connection c, String id, String admin, boolean approve, String reason)
      throws SQLException {
    Sql.update(
        c,
        "UPDATE withdrawal_requests SET status=?,processed_at=now(),processed_by=?,reason=? WHERE"
            + " id=?",
        approve ? "COMPLETED" : "REJECTED",
        admin,
        reason,
        id);
  }
}
