package com.ducky.booking.dao;

import java.sql.*;
import java.util.*;

public final class TopUpRequestDao {
  private static final String SELECT =
      "SELECT t.*,u.full_name,u.email FROM topup_requests t JOIN users u ON u.id=t.account_id ";

  public void cleanup(Connection c) throws SQLException {
    Sql.update(c, "DELETE FROM topup_requests WHERE status='PENDING' AND expires_at<=now()");
  }

  public Map<String, Object> find(Connection c, String id, boolean lock) throws SQLException {
    return Sql.one(c, SELECT + "WHERE t.id=?" + (lock ? " FOR UPDATE OF t" : ""), id);
  }

  public Map<String, Object> byKey(Connection c, String uid, String key) throws SQLException {
    return key == null
        ? null
        : Sql.one(c, SELECT + "WHERE t.account_id=? AND t.request_key=?", uid, key);
  }

  public List<Map<String, Object>> list(Connection c, String uid) throws SQLException {
    return uid == null
        ? Sql.list(c, SELECT + "ORDER BY t.created_at DESC LIMIT 500")
        : Sql.list(c, SELECT + "WHERE t.account_id=? ORDER BY t.created_at DESC", uid);
  }

  public void create(Connection c, String id, String uid, long amount, String key)
      throws SQLException {
    Sql.update(
        c,
        "INSERT INTO topup_requests(id,code,account_id,amount,expires_at,request_key)"
            + " VALUES(?,?,?,?,now()+interval '24 hours',?)",
        id,
        "NP" + id.replace("-", "").substring(0, 16).toUpperCase(),
        uid,
        amount,
        key);
  }

  public void report(Connection c, String id) throws SQLException {
    Sql.update(
        c,
        "UPDATE topup_requests SET reported_at=coalesce(reported_at,now()) WHERE id=? AND"
            + " status='PENDING'",
        id);
  }

  public void approve(Connection c, String id, String admin) throws SQLException {
    Sql.update(
        c,
        "UPDATE topup_requests SET status='PROCESSED',processed_at=now(),processed_by=? WHERE id=?",
        admin,
        id);
  }
}
