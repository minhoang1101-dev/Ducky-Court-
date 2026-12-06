package com.ducky.booking.dao;

import java.sql.*;
import java.util.*;

public final class CourtDao {
  public List<Map<String, Object>> list(Connection c) throws SQLException {
    return Sql.list(c, "SELECT id,code,name FROM courts WHERE active ORDER BY code").stream()
        .map(row -> com.ducky.booking.model.Court.from(row).toMap())
        .toList();
  }

  public Map<String, Object> lock(Connection c, String id) throws SQLException {
    return Sql.one(c, "SELECT id,code,name FROM courts WHERE id=? AND active FOR UPDATE", id);
  }

  public void seed(Connection c, int count) throws SQLException {
    for (int i = 1; i <= count; i++)
      Sql.update(
          c,
          "INSERT INTO courts(id,code,name) VALUES(?,?,?) ON CONFLICT DO NOTHING",
          String.valueOf(i),
          String.format("%02d", i),
          "Sân " + String.format("%02d", i));
  }
}
