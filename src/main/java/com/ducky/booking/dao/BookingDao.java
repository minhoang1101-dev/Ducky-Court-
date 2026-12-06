package com.ducky.booking.dao;

import java.sql.*;
import java.time.*;
import java.util.*;

public final class BookingDao {
  public static final String SELECT =
      "SELECT b.*,c.name AS court_name,u.full_name FROM bookings b JOIN courts c ON"
          + " c.id=b.court_id JOIN users u ON u.id=b.account_id ";

  public Map<String, Object> find(Connection c, String id, boolean lock) throws SQLException {
    return Sql.one(c, SELECT + "WHERE b.id=?" + (lock ? " FOR UPDATE OF b" : ""), id);
  }

  public Map<String, Object> byKey(Connection c, String uid, String key) throws SQLException {
    return key == null
        ? null
        : Sql.one(c, SELECT + "WHERE b.account_id=? AND b.request_key=?", uid, key);
  }

  public List<Map<String, Object>> history(Connection c, String uid) throws SQLException {
    return Sql.list(c, SELECT + "WHERE b.account_id=? ORDER BY b.created_at DESC", uid);
  }

  public List<Map<String, Object>> occupied(Connection c, LocalDate date, boolean admin)
      throws SQLException {
    return Sql.list(
        c,
        "SELECT s.court_id,s.start_hour,b.status,b.account_id,b.id AS booking_id"
            + (admin ? ",u.full_name,u.email,u.phone" : "")
            + " FROM booking_slots s JOIN bookings b ON b.id=s.booking_id "
            + (admin ? "JOIN users u ON u.id=b.account_id " : "")
            + "WHERE s.play_date=? AND (b.status='PAID' OR (b.status='PENDING' AND"
            + " b.expires_at>now()))",
        date);
  }

  public void insert(
      Connection c,
      String id,
      String uid,
      String court,
      LocalDate date,
      int start,
      int duration,
      long price,
      String key)
      throws SQLException {
    Sql.update(
        c,
        "INSERT INTO"
            + " bookings(id,public_id,account_id,court_id,play_date,start_hour,duration,hourly_price,total,status,created_at,expires_at,request_key)"
            + " VALUES(?,?,?,?,?,?,?,?,?,'PENDING',clock_timestamp(),clock_timestamp()+interval '5"
            + " minutes',?)",
        id,
        "DC-" + id.toUpperCase(),
        uid,
        court,
        date,
        start,
        duration,
        price,
        price * duration,
        key);
  }

  public void paid(Connection c, String id) throws SQLException {
    Sql.update(c, "UPDATE bookings SET status='PAID',paid_at=now() WHERE id=?", id);
  }

  public void expire(Connection c) throws SQLException {
    Sql.update(
        c,
        "WITH expired AS (UPDATE bookings SET status='CANCELLED',cancel_reason='Hết thời gian thanh"
            + " toán 5 phút' WHERE status='PENDING' AND expires_at<=now() RETURNING id) DELETE FROM"
            + " booking_slots WHERE booking_id IN (SELECT id FROM expired)");
  }
}
