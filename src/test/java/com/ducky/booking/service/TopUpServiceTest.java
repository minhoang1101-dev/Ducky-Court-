package com.ducky.booking.service;

import static org.junit.jupiter.api.Assertions.*;

import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.integration.DatabaseFixture;
import java.util.*;
import org.junit.jupiter.api.Test;

class TopUpServiceTest extends DatabaseFixture {
  @Test
  void reportDoesNotCreditAndOnlyAdminCanApprove() throws Exception {
    String id = (String) app.topups().create(alice, 200000, "one-request").get("id");
    app.topups().report(alice, id);
    assertEquals(1000000, scalar("SELECT balance FROM wallets WHERE account_id='test-alice'"));
    assertThrows(BusinessException.class, () -> app.topups().approve(bob, id));
    app.topups().approve(admin, id);
    app.topups().approve(admin, id);
    assertEquals(1200000, scalar("SELECT balance FROM wallets WHERE account_id='test-alice'"));
    assertEquals(1, scalar("SELECT count(*) FROM wallet_transactions WHERE type='TOPUP_CREDIT'"));
  }

  @Test
  void cleanupDeletesOnlyExpiredPendingRequests() throws Exception {
    String pending = (String) app.topups().create(alice, 100000).get("id"),
        paid = (String) app.topups().create(alice, 100000).get("id");
    app.topups().approve(admin, paid);
    sql("UPDATE topup_requests SET expires_at=now()-interval '1 second'");
    app.topups().cleanup();
    assertEquals(0, scalar("SELECT count(*) FROM topup_requests WHERE id='" + pending + "'"));
    assertEquals(1, scalar("SELECT count(*) FROM topup_requests WHERE id='" + paid + "'"));
  }

  @Test
  void stableKeyDoesNotCreateMultipleTopups() {
    Map<String, Object> first = app.topups().create(alice, 100000, "retry-key"),
        second = app.topups().create(alice, 100000, "retry-key");
    assertEquals(first.get("id"), second.get("id"));
    assertThrows(BusinessException.class, () -> app.topups().create(alice, 200000, "retry-key"));
  }
}
