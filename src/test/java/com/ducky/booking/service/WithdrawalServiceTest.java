package com.ducky.booking.service;

import static org.junit.jupiter.api.Assertions.*;

import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.integration.DatabaseFixture;
import java.util.*;
import org.junit.jupiter.api.Test;

class WithdrawalServiceTest extends DatabaseFixture {
  private Map<String, Object> request() {
    return Map.of(
        "amount",
        200000,
        "bankCode",
        "VCB",
        "accountNumber",
        "123456789",
        "accountName",
        "TEST USER",
        "requestKey",
        "withdraw-retry");
  }

  @Test
  void retryCannotChangeRecipientNameOrReserveTwice() throws Exception {
    app.withdrawals().create(alice, request());
    Map<String, Object> changed = new HashMap<>(request());
    changed.put("accountName", "ANOTHER PERSON");
    assertThrows(BusinessException.class, () -> app.withdrawals().create(alice, changed));
    assertEquals(200000, scalar("SELECT reserved FROM wallets WHERE account_id='test-alice'"));
    assertEquals(
        1, scalar("SELECT count(*) FROM withdrawal_requests WHERE account_id='test-alice'"));
  }

  @Test
  void reserveAndCompletionAreIdempotent() throws Exception {
    String id = (String) app.withdrawals().create(alice, request()).get("id");
    assertEquals(id, app.withdrawals().create(alice, request()).get("id"));
    assertEquals(200000, scalar("SELECT reserved FROM wallets WHERE account_id='test-alice'"));
    app.withdrawals().process(admin, id, true, "Đã chuyển khoản");
    app.withdrawals().process(admin, id, true, "Đã chuyển khoản");
    assertEquals(800000, scalar("SELECT balance FROM wallets WHERE account_id='test-alice'"));
    assertEquals(0, scalar("SELECT reserved FROM wallets WHERE account_id='test-alice'"));
    assertThrows(
        BusinessException.class, () -> app.withdrawals().process(admin, id, false, "Không chuyển"));
  }

  @Test
  void rejectionReleasesReservedWithoutChangingBalance() throws Exception {
    String id = (String) app.withdrawals().create(alice, request()).get("id");
    assertThrows(
        BusinessException.class, () -> app.withdrawals().process(bob, id, false, "wrong actor"));
    app.withdrawals().process(admin, id, false, "Sai tài khoản nhận");
    app.withdrawals().process(admin, id, false, "Sai tài khoản nhận");
    assertEquals(1000000, scalar("SELECT balance FROM wallets WHERE account_id='test-alice'"));
    assertEquals(0, scalar("SELECT reserved FROM wallets WHERE account_id='test-alice'"));
  }
}
