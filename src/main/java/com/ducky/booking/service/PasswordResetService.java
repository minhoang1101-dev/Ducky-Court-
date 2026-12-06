package com.ducky.booking.service;

import com.ducky.booking.dao.*;
import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.integration.email.EmailSender;
import com.ducky.booking.security.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.logging.Logger;

public final class PasswordResetService implements AutoCloseable {
  public static final String REQUEST_MESSAGE =
      "Nếu email hợp lệ và đã được đăng ký, chúng tôi sẽ gửi mã xác minh đến email của bạn.";
  public static final String SUCCESS_MESSAGE =
      "Đổi mật khẩu thành công. Vui lòng đăng nhập bằng mật khẩu mới.";
  private static final Logger LOG = Logger.getLogger(PasswordResetService.class.getName());
  private final JdbcTransactionManager tx;
  private final EmailSender mail;
  private final Executor delivery;
  private final UserDao users = new UserDao();
  private final PasswordResetDao resets = new PasswordResetDao();

  public PasswordResetService(JdbcTransactionManager tx, EmailSender mail) {
    this(tx, mail, new ThreadPoolExecutor(2, 2, 30, TimeUnit.SECONDS,
        new ArrayBlockingQueue<>(64), runnable -> {
          Thread thread = new Thread(runnable, "ducky-reset-email");
          thread.setDaemon(true);
          return thread;
        }, new ThreadPoolExecutor.AbortPolicy()));
  }

  // Injectable executor lets tests use a fake mail sender without background/network work.
  public PasswordResetService(JdbcTransactionManager tx, EmailSender mail, Executor delivery) {
    this.tx = tx;
    this.mail = mail;
    this.delivery = delivery;
  }

  /** Opaque challenge is kept in the HTTP session. Null means retain the previous challenge. */
  public String request(String rawEmail, String ip) {
    String email = rawEmail == null ? "" : rawEmail.trim().toLowerCase(Locale.ROOT);
    if (email.length() > 254 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
      throw new BusinessException("Vui lòng nhập email hợp lệ.");
    String challenge = SecureTokenGenerator.id();
    String code = SecureTokenGenerator.code();
    // Do equal hashing work for eligible and ineligible addresses; SMTP latency stays off-request.
    String hash = PasswordHasher.hash(code);
    int outcome = tx.transaction(c -> {
      if (!resets.allow(c, "ip:" + TokenDigest.sha256(Objects.toString(ip, "unknown")), 20, 0)) return 0;
      if (!resets.allow(c, "email:" + TokenDigest.sha256(email), 5, 60)) return 0;
      var user = users.credentials(c, email);
      if (user == null) return 1;
      user = users.lock(c, (String) user.get("id"));
      if (!eligible(user)) return 1;
      resets.issue(c, (String) user.get("id"), challenge, hash);
      return 2;
    });
    if (outcome == 0) return null;
    try {
      delivery.execute(() -> {
        if (outcome != 2) return;
        try {
          mail.sendPasswordReset(email, code);
        } catch (RuntimeException failure) {
          // Never log provider bodies, addresses, OTPs, grants or passwords.
          LOG.warning("Password reset email delivery failed; user may retry after cooldown.");
        }
      });
    } catch (RejectedExecutionException busy) {
      LOG.warning("Password reset email queue is full; user may retry after cooldown.");
    }
    return challenge;
  }

  public String verify(String challenge, String code) {
    String grant = SecureTokenGenerator.token();
    boolean accepted = tx.transaction(c -> {
      String account = resets.accountFor(c, challenge);
      if (account == null || !eligible(users.lock(c, account))) return false;
      var row = resets.lock(c, challenge);
      if (row == null || row.get("codeHash") == null || !Boolean.TRUE.equals(row.get("codeAlive"))
          || ((Number) row.get("attempts")).intValue() >= 5) return false;
      resets.attempt(c, challenge);
      if (code == null || !code.matches("[0-9]{6}")
          || !PasswordHasher.verify(code, (String) row.get("codeHash"))) return false;
      resets.authorize(c, challenge, TokenDigest.sha256(grant));
      return true;
    });
    // Throw after commit: incorrect-attempt counters must not be rolled back.
    if (!accepted) throw invalid();
    return grant;
  }

  public void reset(String challenge, String grant, String password, String confirmation) {
    if (password == null || password.length() < 8 || password.length() > 128)
      throw new BusinessException("Mật khẩu cần từ 8 đến 128 ký tự.");
    if (!password.equals(confirmation)) throw new BusinessException("Mật khẩu nhập lại chưa khớp.");
    if (grant == null || grant.length() != 43) throw invalid();
    String hash = PasswordHasher.hash(password);
    boolean changed = tx.transaction(c -> {
      String account = resets.accountFor(c, challenge);
      if (account == null || !eligible(users.lock(c, account))) return false;
      var row = resets.lock(c, challenge);
      if (row == null || !Boolean.TRUE.equals(row.get("grantAlive"))
          || !TokenDigest.sha256(grant).equals(row.get("grantHash"))) return false;
      if (users.resetPassword(c, account, hash) != 1) return false;
      resets.consume(c, account);
      return true;
    });
    if (!changed) throw invalid();
  }

  private static boolean eligible(Map<String, Object> user) {
    return user != null && "USER".equals(user.get("role")) && Boolean.TRUE.equals(user.get("verified"));
  }

  private static BusinessException invalid() {
    return new BusinessException("RESET_INVALID", "Mã hoặc yêu cầu đã hết hiệu lực. Vui lòng thử lại hoặc yêu cầu mã mới.", 400);
  }

  public void close() {
    if (delivery instanceof ExecutorService executor) executor.shutdownNow();
  }

  public void cleanup() {
    tx.transaction(c -> {
      Sql.update(c, "DELETE FROM password_resets WHERE expires_at < clock_timestamp()"
          + " AND (grant_expires_at IS NULL OR grant_expires_at < clock_timestamp())");
      Sql.update(c, "DELETE FROM password_reset_limits WHERE last_request < clock_timestamp() - interval '1 day'");
      return null;
    });
  }
}
