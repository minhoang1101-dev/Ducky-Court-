package com.ducky.booking.dao;

import java.sql.*;
import java.time.*;

public final class BookingSlotDao {
  public boolean occupied(Connection c, String court, LocalDate date, int start, int end)
      throws SQLException {
    return Sql.one(
            c,
            "SELECT booking_id FROM booking_slots WHERE court_id=? AND play_date=? AND"
                + " start_hour>=? AND start_hour<? LIMIT 1",
            court,
            date,
            start,
            end)
        != null;
  }

  public void insert(Connection c, String id, String court, LocalDate date, int start, int duration)
      throws SQLException {
    for (int h = start; h < start + duration; h++) {
      com.ducky.booking.model.BookingSlot slot =
          new com.ducky.booking.model.BookingSlot(court, date, h);
      Sql.update(
          c,
          "INSERT INTO booking_slots(booking_id,court_id,play_date,start_hour) VALUES(?,?,?,?)",
          id,
          slot.courtId(),
          slot.playDate(),
          slot.startHour());
    }
  }
}
