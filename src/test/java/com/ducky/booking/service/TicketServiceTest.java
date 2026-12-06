package com.ducky.booking.service;

import static org.junit.jupiter.api.Assertions.*;

import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.integration.DatabaseFixture;
import java.util.*;
import org.junit.jupiter.api.Test;

class TicketServiceTest extends DatabaseFixture {
  @Test
  void onlyPaidOwnedBookingGetsTicketAndRepeatScanningWorks() throws Exception {
    String id = (String) app.bookings().hold(alice, selection()).get("id");
    assertThrows(BusinessException.class, () -> app.tickets().get(alice, id));
    app.bookings().pay(alice, id);
    assertThrows(BusinessException.class, () -> app.tickets().get(bob, id));
    Map<String, Object> ticket = app.tickets().get(alice, id);
    String token = (String) ticket.get("token");
    assertEquals(id, app.tickets().check(token).get("id"));
    assertEquals(id, app.tickets().check(token).get("id"));
    assertEquals(2, scalar("SELECT scan_count FROM tickets WHERE booking_id='" + id + "'"));
    assertFalse(ticket.containsKey("requestKey"));
    assertThrows(BusinessException.class, () -> app.tickets().check("DUCKY-DEMO:fake"));
  }
}
