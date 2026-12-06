package com.ducky.booking.dao;

import com.ducky.booking.security.SecureTokenGenerator;
import java.sql.*;
import java.util.*;

public final class TicketDao {
  public void create(Connection c, String booking) throws SQLException {
    Sql.update(
        c,
        "INSERT INTO tickets(id,booking_id,token) VALUES(?,?,?)",
        SecureTokenGenerator.id(),
        booking,
        SecureTokenGenerator.token());
  }

  public Map<String, Object> forBooking(Connection c, String id) throws SQLException {
    return Sql.one(c, "SELECT token FROM tickets WHERE booking_id=?", id);
  }

  public Map<String, Object> byToken(Connection c, String token) throws SQLException {
    return Sql.one(c, "SELECT booking_id FROM tickets WHERE token=?", token);
  }

  public void scan(Connection c, String token) throws SQLException {
    Sql.update(
        c, "UPDATE tickets SET scan_count=scan_count+1,last_scanned_at=now() WHERE token=?", token);
  }
}
