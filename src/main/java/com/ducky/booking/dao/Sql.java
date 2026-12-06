package com.ducky.booking.dao;

import java.sql.*;
import java.time.*;
import java.util.*;

public final class Sql {
  private Sql() {}

  public static List<Map<String, Object>> list(Connection c, String sql, Object... args)
      throws SQLException {
    try (PreparedStatement p = c.prepareStatement(sql)) {
      bind(p, args);
      try (ResultSet r = p.executeQuery()) {
        List<Map<String, Object>> list = new ArrayList<>();
        while (r.next()) {
          Map<String, Object> row = new LinkedHashMap<>();
          for (int i = 1; i <= r.getMetaData().getColumnCount(); i++) {
            Object v = r.getObject(i);
            if (v instanceof Timestamp t) v = t.toInstant().toString();
            else if (v instanceof java.sql.Date d) v = d.toLocalDate().toString();
            else if (v instanceof java.sql.Time t) v = t.toLocalTime().toString();
            row.put(camel(r.getMetaData().getColumnLabel(i)), v);
          }
          list.add(row);
        }
        return list;
      }
    }
  }

  public static Map<String, Object> one(Connection c, String sql, Object... args)
      throws SQLException {
    return list(c, sql, args).stream().findFirst().orElse(null);
  }

  public static int update(Connection c, String sql, Object... args) throws SQLException {
    try (PreparedStatement p = c.prepareStatement(sql)) {
      bind(p, args);
      return p.executeUpdate();
    }
  }

  private static void bind(PreparedStatement p, Object[] args) throws SQLException {
    for (int i = 0; i < args.length; i++) {
      Object v = args[i];
      if (v instanceof Instant t) v = Timestamp.from(t);
      p.setObject(i + 1, v);
    }
  }

  private static String camel(String s) {
    StringBuilder b = new StringBuilder();
    boolean upper = false;
    for (char ch : s.toCharArray()) {
      if (ch == '_') upper = true;
      else {
        b.append(upper ? Character.toUpperCase(ch) : ch);
        upper = false;
      }
    }
    return b.toString();
  }
}
