package com.ducky.booking.service;

import static org.junit.jupiter.api.Assertions.*;

import com.ducky.booking.config.*;
import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.integration.DatabaseFixture;
import com.ducky.booking.security.PasswordHasher;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;

class AuthServiceTest extends DatabaseFixture {
  @BeforeEach
  void emailDomain() {
    System.setProperty("EMAIL_VERIFICATION_REQUIRED", "true");
  }

  @AfterEach
  void clearEmailDomain() {
    System.clearProperty("EMAIL_VERIFICATION_REQUIRED");
  }

  private Map<String, Object> form(String suffix) {
    return Map.of(
        "fullName",
        "Sinh Viên " + suffix,
        "email",
        suffix + "@student.vgu.edu.vn",
        "phone",
        "0901234567",
        "password",
        "Password123!",
        "confirmPassword",
        "Password123!");
  }

  @Test
  void publicRegistrationPreservesPendingPasswordOnDuplicate() {
    java.util.concurrent.atomic.AtomicReference<String> otp = new java.util.concurrent.atomic.AtomicReference<>();
    AppContext context = new AppContext(new AppConfig(), (email, code) -> otp.set(code));
    for (String domain : java.util.List.of("gmail.com", "outlook.com", "yahoo.com")) {
      Map<String, Object> input = new HashMap<>(form(domain.replace(".", "")));
      input.put("email", "player@" + domain);
      Map<String, Object> pending = context.auth().register(input);
      String id = String.valueOf(pending.get("id"));
      String originalCode = otp.get();
      input.put("password", "DifferentPassword123!");
      input.put("confirmPassword", "DifferentPassword123!");
      assertThrows(BusinessException.class, () -> context.auth().register(input));
      assertThrows(BusinessException.class, () -> context.auth().resumeVerification("player@" + domain, "DifferentPassword123!"));
      assertNotNull(context.auth().resumeVerification("player@" + domain, "Password123!"));
      assertEquals(true, context.auth().verify(id, originalCode).get("verified"));
      assertNotNull(context.auth().login("player@" + domain, "Password123!"));
    }
  }

  @Test
  void registrationWithoutOtpCreatesActiveUserAndEmptyWalletWithoutSendingMail() throws Exception {
    System.setProperty("EMAIL_VERIFICATION_REQUIRED", "false");
    AppContext context =
        new AppContext(new AppConfig(), (email, code) -> fail("OTP must not be sent"));
    Map<String, Object> input = new HashMap<>(form("nootp"));
    input.put("email", "nootp@gmail.com");
    Map<String, Object> user = context.auth().register(input);
    assertEquals(true, user.get("verified"));
    assertEquals("USER", user.get("role"));
    assertFalse(user.containsKey("passwordHash"));
    assertEquals(user.get("id"), context.auth().login("nootp@gmail.com", "Password123!").get("id"));
    assertEquals(0, scalar("SELECT count(*) FROM email_verifications"));
    assertEquals(
        0, scalar("SELECT balance FROM wallets WHERE account_id='" + user.get("id") + "'"));
    assertThrows(BusinessException.class, () -> context.auth().register(input));
  }

  @Test
  void oldPendingAccountRequiresCorrectPasswordBeforeActivationWhenOtpDisabled() throws Exception {
    AppContext context = new AppContext(new AppConfig(), (email, code) -> {});
    context.auth().register(form("pendingold"));
    System.setProperty("EMAIL_VERIFICATION_REQUIRED", "false");
    assertThrows(
        BusinessException.class,
        () -> context.auth().login("pendingold@student.vgu.edu.vn", "wrong"));
    assertEquals(1, scalar("SELECT count(*) FROM email_verifications"));
    assertEquals(
        true,
        context.auth().login("pendingold@student.vgu.edu.vn", "Password123!").get("verified"));
    assertEquals(0, scalar("SELECT count(*) FROM email_verifications"));
  }

  @Test
  void verificationConsumesCodeAndLoginUsesSaltedPassword() {
    try {
      AtomicReference<String> code = new AtomicReference<>();
      AppContext context = new AppContext(new AppConfig(), (email, value) -> code.set(value));
      Map<String, Object> pending = context.auth().register(form("registration"));
      String id = (String) pending.get("id");
      assertNotNull(code.get());
      assertFalse(pending.containsKey("codeHash"));
      assertThrows(
          BusinessException.class,
          () -> context.auth().login("registration@student.vgu.edu.vn", "Password123!"));
      Map<String, Object> user = context.auth().verify(id, code.get());
      assertEquals(true, user.get("verified"));
      assertFalse(user.containsKey("passwordHash"));
      assertThrows(BusinessException.class, () -> context.auth().verify(id, code.get()));
      assertEquals(
          user.get("id"),
          context.auth().login("registration@student.vgu.edu.vn", "Password123!").get("id"));
      assertThrows(BusinessException.class, () -> context.auth().register(form("registration")));
    } finally {
    }
  }

  @Test
  void wrongAttemptsPersistAndBlockEvenCorrectSixthAttempt() throws Exception {
    try {
      AtomicReference<String> code = new AtomicReference<>();
      AppContext context = new AppContext(new AppConfig(), (email, value) -> code.set(value));
      String id = (String) context.auth().register(form("limits")).get("id");
      for (int i = 0; i < 5; i++)
        assertThrows(BusinessException.class, () -> context.auth().verify(id, "wrong"));
      assertEquals(5, scalar("SELECT attempts FROM email_verifications WHERE id='" + id + "'"));
      assertThrows(BusinessException.class, () -> context.auth().verify(id, code.get()));
      assertThrows(BusinessException.class, () -> context.auth().resend(id));
    } finally {
    }
  }

  @Test
  void hashesAreSaltedAndNeverAcceptWrongPassword() {
    String first = PasswordHasher.hash("Password123!"),
        second = PasswordHasher.hash("Password123!");
    assertNotEquals(first, second);
    assertTrue(PasswordHasher.verify("Password123!", first));
    assertFalse(PasswordHasher.verify("incorrect", first));
    assertFalse(PasswordHasher.verify("Password123!", "malformed"));
  }

  @Test
  void lostRegistrationSessionCanResumeOnlyWithCorrectPassword() throws Exception {
    AtomicReference<String> code = new AtomicReference<>();
    AppContext context = new AppContext(new AppConfig(), (email, value) -> code.set(value));
    Map<String, Object> pending = context.auth().register(form("resume"));
    String email = "resume@student.vgu.edu.vn";
    assertThrows(
        BusinessException.class, () -> context.auth().resumeVerification(email, "incorrect"));
    Map<String, Object> resumed = context.auth().resumeVerification(email, "Password123!");
    assertEquals(pending.get("id"), resumed.get("id"));
    assertFalse(resumed.containsKey("codeHash"));
    assertFalse(resumed.containsKey("accountId"));
    assertThrows(BusinessException.class, () -> context.auth().login(email, "Password123!"));
    assertEquals(
        1, scalar("SELECT sends FROM email_verifications WHERE id='" + pending.get("id") + "'"));
    context.auth().verify(resumed.get("id").toString(), code.get());
    assertEquals(true, context.auth().login(email, "Password123!").get("verified"));
    assertThrows(
        BusinessException.class, () -> context.auth().resumeVerification(email, "Password123!"));
  }

  @Test
  void emailFailureDoesNotLeaveAnUnusableAccount() throws Exception {
    AppContext context =
        new AppContext(
            new AppConfig(),
            (email, code) -> {
              throw new BusinessException("Email temporarily unavailable");
            });
    assertThrows(BusinessException.class, () -> context.auth().register(form("mailfailure")));
    assertEquals(
        0, scalar("SELECT count(*) FROM users WHERE email='mailfailure@student.vgu.edu.vn'"));
    assertEquals(0, scalar("SELECT count(*) FROM email_verifications"));
    assertEquals(2, scalar("SELECT count(*) FROM wallets"));
  }
}
