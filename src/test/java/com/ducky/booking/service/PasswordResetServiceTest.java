package com.ducky.booking.service;

import static org.junit.jupiter.api.Assertions.*;
import com.ducky.booking.config.DatabaseConnection;
import com.ducky.booking.dao.JdbcTransactionManager;
import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.integration.DatabaseFixture;
import com.ducky.booking.security.PasswordHasher;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.*;

class PasswordResetServiceTest extends DatabaseFixture {
  private PasswordResetService resets;
  private final AtomicReference<String> otp = new AtomicReference<>();
  private final AtomicInteger sent = new AtomicInteger();
  private final String email = "test-alice@student.vgu.edu.vn";

  @BeforeEach
  void resetService() {
    resets = new PasswordResetService(new JdbcTransactionManager(new DatabaseConnection()),
        (address, code) -> { otp.set(code); sent.incrementAndGet(); }, Runnable::run);
  }

  private void cooldown() throws Exception {
    sql("UPDATE password_reset_limits SET last_request=now()-interval '61 seconds'");
  }

  @Test
  void changesPasswordOnceAndRevokesOldSessionsWithoutChangingWallet() throws Exception {
    var oldLogin = app.auth().login(email, "TestingPassword123!");
    long wallet = scalar("SELECT balance FROM wallets WHERE account_id='test-alice'");
    String challenge = resets.request(email, "127.0.0.1");
    assertTrue(otp.get().matches("[0-9]{6}"));
    try (var c = new DatabaseConnection().open(); var s = c.createStatement();
        var r = s.executeQuery("SELECT code_hash FROM password_resets")) {
      assertTrue(r.next());
      assertNotEquals(otp.get(), r.getString(1));
      assertTrue(PasswordHasher.verify(otp.get(), r.getString(1)));
    }
    String grant = resets.verify(challenge, otp.get());
    assertThrows(BusinessException.class, () -> resets.verify(challenge, otp.get()));
    assertThrows(BusinessException.class, () -> resets.reset(challenge, "verified=true", "NewPassword123!", "NewPassword123!"));
    resets.reset(challenge, grant, "NewPassword123!", "NewPassword123!");
    assertThrows(BusinessException.class, () -> resets.reset(challenge, grant, "AgainPassword123!", "AgainPassword123!"));
    assertThrows(BusinessException.class, () -> app.auth().login(email, "TestingPassword123!"));
    var fresh = app.auth().login(email, "NewPassword123!");
    assertFalse(app.auth().sessionValid(alice, oldLogin.get("authVersion")));
    assertTrue(app.auth().sessionValid(alice, fresh.get("authVersion")));
    assertFalse(app.auth().sessionValid(alice, null));
    assertEquals(0, scalar("SELECT count(*) FROM password_resets"));
    assertEquals(wallet, scalar("SELECT balance FROM wallets WHERE account_id='test-alice'"));
    assertNotNull(app.auth().login("test-admin@student.vgu.edu.vn", "TestingPassword123!"));
  }

  @Test
  void unknownAdminAndUnverifiedGetOpaqueChallengesButNoEmailOrAccountChanges() throws Exception {
    sql("UPDATE users SET verified=false WHERE id='test-bob'");
    for (String address : List.of("absent@gmail.com", "test-admin@student.vgu.edu.vn", "test-bob@student.vgu.edu.vn")) {
      String challenge = resets.request(address, "127.0.0.2");
      assertNotNull(challenge);
      assertThrows(BusinessException.class, () -> resets.verify(challenge, "123456"));
    }
    assertEquals(0, sent.get());
    assertEquals(0, scalar("SELECT count(*) FROM password_resets"));
    assertEquals(3, scalar("SELECT count(*) FROM users"));
    assertEquals(1, scalar("SELECT count(*) FROM users WHERE id='test-bob' AND NOT verified"));
    assertNotNull(app.auth().login("test-admin@student.vgu.edu.vn", "TestingPassword123!"));
    assertThrows(BusinessException.class, () -> resets.request("bad-email", "127.0.0.2"));
  }

  @Test
  void incorrectCodesCommitAttemptsAndStopAfterFive() throws Exception {
    String challenge = resets.request(email, "127.0.0.3");
    String wrong = "000000".equals(otp.get()) ? "111111" : "000000";
    for (int i = 0; i < 5; i++) assertThrows(BusinessException.class, () -> resets.verify(challenge, wrong));
    assertEquals(5, scalar("SELECT attempts FROM password_resets"));
    assertThrows(BusinessException.class, () -> resets.verify(challenge, otp.get()));
  }

  @Test
  void expiredOtpAndExpiredGrantFail() throws Exception {
    String challenge = resets.request(email, "127.0.0.4");
    sql("UPDATE password_resets SET expires_at=now()-interval '1 second'");
    assertThrows(BusinessException.class, () -> resets.verify(challenge, otp.get()));
    cooldown();
    String fresh = resets.request(email, "127.0.0.4");
    String grant = resets.verify(fresh, otp.get());
    sql("UPDATE password_resets SET grant_expires_at=now()-interval '1 second'");
    assertThrows(BusinessException.class, () -> resets.reset(fresh, grant, "NewPassword123!", "NewPassword123!"));
    assertNotNull(app.auth().login(email, "TestingPassword123!"));
  }

  @Test
  void resendEnforcesCooldownAccountLimitAndInvalidatesPreviousChallengeAndGrant() throws Exception {
    String original = resets.request(email, "127.0.0.5");
    String originalCode = otp.get();
    assertNull(resets.request(email, "127.0.0.6"));
    assertEquals(1, sent.get());
    String grant = resets.verify(original, originalCode);
    cooldown();
    String fresh = resets.request(email, "127.0.0.6");
    assertNotEquals(original, fresh);
    assertThrows(BusinessException.class, () -> resets.verify(original, originalCode));
    assertThrows(BusinessException.class, () -> resets.reset(original, grant, "NewPassword123!", "NewPassword123!"));
    for (int i = 0; i < 3; i++) { cooldown(); assertNotNull(resets.request(email, "127.0.0.6")); }
    cooldown();
    assertNull(resets.request(email, "127.0.0.7"));
    assertEquals(5, sent.get());
  }

  @Test
  void ipLimitAppliesEvenToUnknownAddressesAndResetsAfterAnHour() throws Exception {
    for (int i = 0; i < 20; i++) assertNotNull(resets.request("missing" + i + "@gmail.com", "127.0.0.8"));
    assertNull(resets.request(email, "127.0.0.8"));
    assertEquals(0, sent.get());
    sql("UPDATE password_reset_limits SET window_start=now()-interval '61 minutes', last_request=now()-interval '61 minutes'");
    assertNotNull(resets.request(email, "127.0.0.8"));
    assertEquals(1, sent.get());
  }

  @Test
  void roleIsCheckedAgainAtVerificationAndReset() throws Exception {
    String challenge = resets.request(email, "127.0.0.9");
    sql("UPDATE users SET role='ADMIN' WHERE id='test-alice'");
    assertThrows(BusinessException.class, () -> resets.verify(challenge, otp.get()));
    sql("UPDATE users SET role='USER' WHERE id='test-alice'");
    String grant = resets.verify(challenge, otp.get());
    sql("UPDATE users SET role='ADMIN' WHERE id='test-alice'");
    assertThrows(BusinessException.class, () -> resets.reset(challenge, grant, "NewPassword123!", "NewPassword123!"));
    assertNotNull(app.auth().login(email, "TestingPassword123!"));
  }

  @Test
  void invalidNewPasswordDoesNotConsumeGrant() {
    String challenge = resets.request(email, "127.0.0.10");
    String grant = resets.verify(challenge, otp.get());
    assertThrows(BusinessException.class, () -> resets.reset(challenge, grant, "short", "short"));
    assertThrows(BusinessException.class, () -> resets.reset(challenge, grant, "ValidPassword123!", "DifferentPassword123!"));
    resets.reset(challenge, grant, "ValidPassword123!", "ValidPassword123!");
  }

  @Test
  void concurrentVerificationAndResetEachSucceedOnlyOnce() throws Exception {
    String challenge = resets.request(email, "127.0.0.11");
    String code = otp.get();
    try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
      CountDownLatch start = new CountDownLatch(1);
      Callable<String> verify = () -> { start.await(); try { return resets.verify(challenge, code); } catch (BusinessException rejected) { return null; } };
      var first = pool.submit(verify); var second = pool.submit(verify); start.countDown();
      List<String> grants = new ArrayList<>(Arrays.asList(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS)));
      grants.removeIf(Objects::isNull);
      assertEquals(1, grants.size());
      CountDownLatch resetStart = new CountDownLatch(1);
      Callable<Boolean> reset = () -> { resetStart.await(); try { resets.reset(challenge, grants.getFirst(), "ConcurrentPassword123!", "ConcurrentPassword123!"); return true; } catch (BusinessException rejected) { return false; } };
      var a = pool.submit(reset); var b = pool.submit(reset); resetStart.countDown();
      assertNotEquals(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS));
      assertEquals(1, scalar("SELECT auth_version FROM users WHERE id='test-alice'"));
    }
  }

  @Test
  void simultaneousRequestsSendAtMostOneEmail() throws Exception {
    try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
      CountDownLatch start = new CountDownLatch(1);
      Callable<String> request = () -> { start.await(); return resets.request(email, "127.0.0.12"); };
      var a = pool.submit(request); var b = pool.submit(request); start.countDown();
      String first = a.get(10, TimeUnit.SECONDS), second = b.get(10, TimeUnit.SECONDS);
      assertTrue((first == null) != (second == null));
      assertEquals(1, sent.get());
    }
  }

  @Test
  void resetOtpCannotVerifyRegistrationAndDeliveryFailureDoesNotExposeAccount() throws Exception {
    sql("INSERT INTO email_verifications(id,account_id,code_hash,expires_at,last_sent_at) VALUES('registration-code','test-bob','unused',now()+interval '10 minutes',now())");
    String challenge = resets.request(email, "127.0.0.13");
    assertThrows(BusinessException.class, () -> app.auth().verify(challenge, otp.get()));
    assertThrows(BusinessException.class, () -> resets.verify("registration-code", otp.get()));
    assertEquals(1, scalar("SELECT count(*) FROM email_verifications"));
    PasswordResetService unavailable = new PasswordResetService(new JdbcTransactionManager(new DatabaseConnection()),
        (address, code) -> { throw new BusinessException("EMAIL_SEND_FAILED", "Unavailable", 503); }, Runnable::run);
    assertNotNull(unavailable.request("test-bob@student.vgu.edu.vn", "127.0.0.14"));
  }

  @Test
  void migrationIsRepeatableAndPreservesExistingData() throws Exception {
    String migration = Files.readString(Path.of("database/migrations/006_password_reset.sql"));
    // Only this fixture's isolated disposable schema: simulate the pre-migration layout.
    sql("DROP TABLE password_resets; DROP TABLE password_reset_limits; ALTER TABLE users DROP COLUMN auth_version");
    sql(migration); sql(migration);
    assertEquals(3, scalar("SELECT count(*) FROM users"));
    assertEquals(2, scalar("SELECT count(*) FROM wallets"));
  }
}
