package com.ducky.booking.dao;

import java.sql.*;
import java.time.*;
import java.util.*;

public final class EmailVerificationDao {
  public Map<String, Object> forAccount(Connection c, String accountId) throws SQLException {
    Map<String, Object> row =
        Sql.one(c, "SELECT id FROM email_verifications WHERE account_id=?", accountId);
    return row == null ? null : find(c, String.valueOf(row.get("id")), false);
  }

  public Map<String, Object> find(Connection c, String id, boolean lock) throws SQLException {
    return Sql.one(
        c,
        "SELECT v.*,u.email,u.full_name,u.phone FROM email_verifications v JOIN users"
            + " u ON u.id=v.account_id WHERE v.id=?"
            + (lock ? " FOR UPDATE OF v" : ""),
        id);
  }

  public void insert(Connection c, String id, String uid, String hash) throws SQLException {
    Sql.update(
        c,
        "INSERT INTO email_verifications(id,account_id,code_hash,expires_at,last_sent_at)"
            + " VALUES(?,?,?,now()+interval '10 minutes',now())",
        id,
        uid,
        hash);
  }

  public void attempt(Connection c, String id) throws SQLException {
    Sql.update(c, "UPDATE email_verifications SET attempts=attempts+1 WHERE id=?", id);
  }

  public void resend(Connection c, String id, String hash) throws SQLException {
    Sql.update(
        c,
        "UPDATE email_verifications SET code_hash=?,expires_at=now()+interval '10"
            + " minutes',last_sent_at=now(),attempts=0,sends=sends+1 WHERE id=?",
        hash,
        id);
  }
}
