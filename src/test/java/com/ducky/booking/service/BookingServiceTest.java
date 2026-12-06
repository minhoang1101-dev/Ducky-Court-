package com.ducky.booking.service;

import static org.junit.jupiter.api.Assertions.*;

import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.integration.DatabaseFixture;
import java.util.*;
import org.junit.jupiter.api.Test;

class BookingServiceTest extends DatabaseFixture {
  @Test
  void holdDoesNotDebitAndRequestRetryReturnsSameBooking() throws Exception {
    Map<String, Object> input = selection();
    Map<String, Object> first = app.bookings().hold(alice, input),
        second = app.bookings().hold(alice, input);
    assertEquals(first.get("id"), second.get("id"));
    assertEquals(1000000, scalar("SELECT balance FROM wallets WHERE account_id='test-alice'"));
    assertEquals(2, scalar("SELECT count(*) FROM booking_slots"));
  }

  @Test
  void expiredBookingCannotPayAndCleanupReleasesEveryHour() throws Exception {
    String id = (String) app.bookings().hold(alice, selection()).get("id");
    sql("UPDATE bookings SET expires_at=now()-interval '1 second' WHERE id='" + id + "'");
    assertEquals(
        "BOOKING_EXPIRED",
        assertThrows(BusinessException.class, () -> app.bookings().pay(alice, id)).getCode());
    app.bookings().cleanup();
    assertEquals(0, scalar("SELECT count(*) FROM booking_slots"));
    assertEquals("CANCELLED", app.bookings().detail(alice, id).get("status"));
    assertEquals(1000000, scalar("SELECT balance FROM wallets WHERE account_id='test-alice'"));
  }

  @Test
  void rejectsFractionalDurationAndHoursPastClosing() throws Exception {
    Map<String, Object> input = new HashMap<>(selection());
    input.put("duration", 1.5);
    assertThrows(BusinessException.class, () -> app.bookings().hold(alice, input));
    input.put("duration", 2);
    input.put("startHour", 20);
    assertThrows(BusinessException.class, () -> app.bookings().hold(alice, input));
  }
}
