package com.ducky.booking.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.ducky.booking.exception.BusinessException;
import org.junit.jupiter.api.Test;

class AccessControlIT extends DatabaseFixture {
  @Test
  void anotherAccountCannotReadOrPayTheBooking() throws Exception {
    var booking = app.bookings().hold(alice, selection());
    String id = booking.get("id").toString();
    assertThrows(BusinessException.class, () -> app.bookings().detail(bob, id));
    assertThrows(BusinessException.class, () -> app.bookings().pay(bob, id));
    app.bookings().pay(alice, id);
    assertThrows(BusinessException.class, () -> app.tickets().get(bob, id));
  }
}
