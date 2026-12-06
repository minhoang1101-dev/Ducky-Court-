package com.ducky.booking.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.ducky.booking.exception.BusinessException;
import org.junit.jupiter.api.Test;

class WalletTransactionIT extends DatabaseFixture {
  @Test
  void repeatedPaymentDebitsOnlyOnceAndCreatesOneTicket() throws Exception {
    var held = app.bookings().hold(alice, selection());
    String id = held.get("id").toString();
    app.bookings().pay(alice, id);
    app.bookings().pay(alice, id);
    assertEquals(880000, scalar("SELECT balance FROM wallets WHERE account_id='test-alice'"));
    assertEquals(1, scalar("SELECT count(*) FROM tickets"));
    assertEquals(
        1, scalar("SELECT count(*) FROM wallet_transactions WHERE type='BOOKING_PAYMENT'"));
  }

  @Test
  void insufficientFundsLeavesBookingAndTicketUnpaid() throws Exception {
    sql("UPDATE wallets SET balance=100 WHERE account_id='test-alice'");
    var held = app.bookings().hold(alice, selection());
    assertThrows(
        BusinessException.class, () -> app.bookings().pay(alice, held.get("id").toString()));
    assertEquals(100, scalar("SELECT balance FROM wallets WHERE account_id='test-alice'"));
    assertEquals(0, scalar("SELECT count(*) FROM tickets"));
    assertEquals(1, scalar("SELECT count(*) FROM bookings WHERE status='PENDING'"));
  }

  @Test
  void expiredBookingCannotPayAndSlotsAreReleased() throws Exception {
    var held = app.bookings().hold(alice, selection());
    sql("UPDATE bookings SET expires_at=now()-interval '1 minute'");
    assertThrows(
        BusinessException.class, () -> app.bookings().pay(alice, held.get("id").toString()));
    app.bookings().expire();
    assertEquals(0, scalar("SELECT count(*) FROM booking_slots"));
    assertEquals(1000000, scalar("SELECT balance FROM wallets WHERE account_id='test-alice'"));
  }
}
