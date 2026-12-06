package com.ducky.booking.dao;

import java.sql.*;
import java.util.*;

public final class UserDao {
  public static final String FIELDS =
      "u.id,u.full_name,u.email,u.phone,u.role,u.verified,u.auth_version";

  public int resetPassword(Connection c, String id, String hash) throws SQLException {
    return Sql.update(c, "UPDATE users SET password_hash=?, auth_version=auth_version+1"
        + " WHERE id=? AND role='USER' AND verified=true", hash, id);
  }

  public Map<String, Object> find(Connection c, String id) throws SQLException {
    return Sql.one(c, "SELECT " + FIELDS + " FROM users u WHERE u.id=?", id);
  }

  public Map<String, Object> credentials(Connection c, String email) throws SQLException {
    return Sql.one(c, "SELECT " + FIELDS + ",u.password_hash FROM users u WHERE email=?", email);
  }

  public Map<String, Object> lock(Connection c, String id) throws SQLException {
    return Sql.one(c, "SELECT " + FIELDS + " FROM users u WHERE id=? FOR UPDATE", id);
  }

  public void insert(
      Connection c,
      String id,
      String name,
      String email,
      String phone,
      String hash,
      String role,
      boolean verified)
      throws SQLException {
    Sql.update(
        c,
        "INSERT INTO users(id,full_name,email,phone,password_hash,role,verified)"
            + " VALUES(?,?,?,?,?,?,?)",
        id,
        name,
        email,
        phone,
        hash,
        role,
        verified);
    if ("USER".equals(role)) Sql.update(c, "INSERT INTO wallets(account_id) VALUES(?)", id);
  }

  public void verify(Connection c, String id) throws SQLException {
    Sql.update(c, "UPDATE users SET verified=true WHERE id=?", id);
    Sql.update(c, "DELETE FROM email_verifications WHERE account_id=?", id);
  }

  public List<Map<String, Object>> search(Connection c, String query) throws SQLException {
    return Sql.list(
        c,
        "SELECT "
            + FIELDS
            + ",coalesce(w.balance,0) AS balance,coalesce(w.reserved,0) AS reserved,"
            + "coalesce(w.balance-w.reserved,0) AS available FROM users u LEFT JOIN wallets w"
            + " ON w.account_id=u.id WHERE u.email ILIKE ? OR u.full_name ILIKE ? OR u.phone"
            + " ILIKE ? ORDER BY u.created_at DESC LIMIT 100",
        "%" + query + "%",
        "%" + query + "%",
        "%" + query + "%");
  }
}
