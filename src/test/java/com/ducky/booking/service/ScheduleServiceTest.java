package com.ducky.booking.service;

import static org.junit.jupiter.api.Assertions.*;

import com.ducky.booking.integration.DatabaseFixture;
import java.util.*;
import org.junit.jupiter.api.Test;

class ScheduleServiceTest extends DatabaseFixture {
  @SuppressWarnings("unchecked")
  private List<Map<String, Object>> slots(String date, String viewer) {
    return (List<Map<String, Object>>) app.schedule().get(date, false, viewer).get("slots");
  }

  @Test
  void onlyOwnerReceivesBookingLinkForPendingAndPaidSlots() throws Exception {
    var input = selection();
    String date = input.get("playDate").toString();
    String id = app.bookings().hold(alice, input).get("id").toString();
    for (String status : List.of("PENDING", "PAID")) {
      if (status.equals("PAID")) app.bookings().pay(alice, id);
      var own = slots(date, alice).stream().filter(s -> Boolean.TRUE.equals(s.get("isOwn"))).toList();
      assertEquals(2, own.size());
      for (var slot : own) {
        assertEquals(id, slot.get("bookingId"));
        assertEquals(status, slot.get("status"));
        assertFalse(slot.containsKey("accountId"));
        assertFalse(slot.containsKey("email"));
      }
      for (String viewer : Arrays.asList(bob, null)) {
        for (var slot : slots(date, viewer)) {
          assertEquals(false, slot.get("isOwn"));
          assertFalse(slot.containsKey("bookingId"));
          assertFalse(slot.containsKey("fullName"));
          assertFalse(slot.containsKey("accountId"));
        }
      }
    }
  }

  @Test
  void expiredHoldDoesNotLeaveAnOwnerLinkOnSchedule() throws Exception {
    var input = selection();
    String id = app.bookings().hold(alice, input).get("id").toString();
    sql("UPDATE bookings SET expires_at=now()-interval '1 second' WHERE id='" + id + "'");
    for (var slot : slots(input.get("playDate").toString(), alice)) {
      assertEquals("FREE", slot.get("status"));
      assertEquals(false, slot.get("isOwn"));
      assertFalse(slot.containsKey("bookingId"));
    }
  }
}
