package com.ducky.booking.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.ducky.booking.exception.BusinessException;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;

class TopUpApprovalIT extends DatabaseFixture {
  @Test
  void concurrentApprovalsCreditExactlyOnce() throws Exception {
    String id = app.topups().create(alice, 200000, "topup-idempotency").get("id").toString();
    var gate = new CountDownLatch(1);
    try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
      var a =
          pool.submit(
              () -> {
                gate.await();
                return app.topups().approve(admin, id);
              });
      var b =
          pool.submit(
              () -> {
                gate.await();
                return app.topups().approve(admin, id);
              });
      gate.countDown();
      a.get(20, TimeUnit.SECONDS);
      b.get(20, TimeUnit.SECONDS);
    }
    assertEquals(1200000, scalar("SELECT balance FROM wallets WHERE account_id='test-alice'"));
    assertEquals(1, scalar("SELECT count(*) FROM wallet_transactions WHERE type='TOPUP_CREDIT'"));
  }

  @Test
  void ordinaryUserCannotApproveTopup() {
    String id = app.topups().create(alice, 200000, "request").get("id").toString();
    assertThrows(BusinessException.class, () -> app.topups().approve(bob, id));
  }

  @Test
  void withdrawnMoneyIsReservedAndRejectedOnce() throws Exception {
    var request =
        app.withdrawals()
            .create(
                alice,
                Map.of(
                    "amount",
                    950000,
                    "bankCode",
                    "VCB",
                    "accountNumber",
                    "123456789",
                    "accountName",
                    "Alice",
                    "requestKey",
                    "withdraw-key"));
    var booking = app.bookings().hold(alice, selection());
    assertThrows(
        BusinessException.class, () -> app.bookings().pay(alice, booking.get("id").toString()));
    assertEquals(950000, scalar("SELECT reserved FROM wallets WHERE account_id='test-alice'"));
    String id = request.get("id").toString();
    app.withdrawals().process(admin, id, false, "Thông tin tài khoản cần sửa");
    app.withdrawals().process(admin, id, false, "Thông tin tài khoản cần sửa");
    assertEquals(0, scalar("SELECT reserved FROM wallets WHERE account_id='test-alice'"));
    assertEquals(1000000, scalar("SELECT balance FROM wallets WHERE account_id='test-alice'"));
  }
}
