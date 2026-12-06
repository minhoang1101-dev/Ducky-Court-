package com.ducky.booking.config;

import com.ducky.booking.dao.*;
import com.ducky.booking.integration.email.*;
import com.ducky.booking.service.*;

public final class AppContext implements AutoCloseable {
  private final AppConfig config;
  private final JdbcTransactionManager tx;
  private final AuthService auth;
  private final PasswordResetService passwordResets;
  private final UserService users;
  private final ScheduleService schedule;
  private final BookingService bookings;
  private final TopUpService topups;
  private final WalletService wallet;
  private final WithdrawalService withdrawals;
  private final TicketService tickets;

  
public AppContext(AppConfig config) {
    this(
        config,
        "BREVO".equalsIgnoreCase(
            config.get("EMAIL_PROVIDER", "SMTP")
        )
            ? brevo(config)
            : new SmtpEmailSender(config)
    );
}

  private static EmailSender brevo(AppConfig config) {
    EmailSender sender = new BrevoEmailSender(config);
    return config.bool("SMTP_FALLBACK_ENABLED", false)
        ? new FallbackEmailSender(sender, new SmtpEmailSender(config)) : sender;
  }


  public AppContext(AppConfig config, EmailSender mail) {
    this.config = config;
    tx = new JdbcTransactionManager(new DatabaseConnection(config));
    auth = new AuthService(tx, config, mail);
    passwordResets = new PasswordResetService(tx, mail);
    users = new UserService(tx);
    schedule = new ScheduleService(tx, config);
    bookings = new BookingService(tx, config);
    topups = new TopUpService(tx, config);
    wallet = new WalletService(tx, topups);
    withdrawals = new WithdrawalService(tx);
    tickets = new TicketService(tx);
  }

  public AppConfig config() {
    return config;
  }

  public AuthService auth() {
    return auth;
  }

  public PasswordResetService passwordResets() {
    return passwordResets;
  }

  public UserService users() {
    return users;
  }

  public ScheduleService schedule() {
    return schedule;
  }

  public BookingService bookings() {
    return bookings;
  }

  public TopUpService topups() {
    return topups;
  }

  public WalletService wallet() {
    return wallet;
  }

  public WithdrawalService withdrawals() {
    return withdrawals;
  }

  public TicketService tickets() {
    return tickets;
  }

  public void bootstrapAdmin() {
    auth.bootstrapAdmin();
  }

  public void seedCourts() {
    int count = (int) config.number("COURT_COUNT", 4);
    if (count < 1 || count > 100) throw new IllegalArgumentException("COURT_COUNT must be 1..100");
    tx.transaction(
        c -> {
          new CourtDao().seed(c, count);
          return null;
        });
  }

  public void cleanup() {
    bookings.cleanup();
    topups.cleanup();
    passwordResets.cleanup();
  }

  public void close() { passwordResets.close(); }
}
