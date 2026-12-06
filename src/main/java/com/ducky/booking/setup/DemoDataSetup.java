package com.ducky.booking.setup;

import com.ducky.booking.config.*;
import com.ducky.booking.security.PasswordHasher;
import com.ducky.booking.security.SecureTokenGenerator;
import java.sql.*;
import java.time.*;
import java.util.*;

/** Explicit, fictional dataset. Never runs during normal application startup. */
public final class DemoDataSetup {
  private static final String PREFIX = "ducky-demo-v1-";
  private static final long CREDIT = 1500000;

  public static void main(String[] args) throws Exception {
    if (args.length != 1 || !"--seed-demo".equals(args[0]))
      throw new IllegalArgumentException("Pass --seed-demo to insert fictional data explicitly.");
    String password = System.getenv("DEMO_ACCOUNT_PASSWORD");
    if (password == null || password.length() < 12)
      throw new IllegalArgumentException(
          "Set a private DEMO_ACCOUNT_PASSWORD of at least 12 characters.");
    AppConfig config = new AppConfig();
    try (AppContext app = new AppContext(config)) {
      app.bootstrapAdmin();
    }
    DatabaseConnection database = new DatabaseConnection(config);
    try (Connection c = database.open()) {
      c.setAutoCommit(false);
      try {
        database.selectTransactionSchema(c);
        execute(c, "SELECT pg_advisory_xact_lock(781521396)");
        if (scalar(c, "SELECT count(*) FROM wallet_transactions WHERE reference LIKE ?", PREFIX + "credit-%") != 0) {
          c.rollback();
          System.out.println("Demo dataset already exists; no sample data changed.");
          return;
        }
        String admin;
        try (PreparedStatement s =
            c.prepareStatement("SELECT id FROM users WHERE email=? AND role='ADMIN'")) {
          s.setString(1, config.get("ADMIN_EMAIL", "").toLowerCase(Locale.ROOT));
          try (ResultSet r = s.executeQuery()) {
            if (!r.next())
              throw new IllegalStateException("Configure Admin before seeding demo data.");
            admin = r.getString(1);
          }
        }
        List<String> courts = new ArrayList<>();
        try (Statement s = c.createStatement();
            ResultSet r =
                s.executeQuery("SELECT id FROM courts WHERE active ORDER BY code LIMIT 4")) {
          while (r.next()) courts.add(r.getString(1));
        }
        if (courts.size() != 4) throw new IllegalStateException("Expected four active courts.");
        String[] names = {
          "Nguyễn Minh Anh",
          "Trần Hoàng Nam",
          "Lê Ngọc Mai",
          "Phạm Gia Huy",
          "Võ Thu Hà",
          "Đặng Quốc Bảo"
        };
        Instant now = Instant.now();
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        int currentHour = ZonedDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh")).getHour();
        long price = config.number("HOURLY_PRICE", 60000);
        for (int u = 0; u < names.length; u++) {
          String uid = PREFIX + "user-" + u;
          execute(
              c,
              "INSERT INTO"
                  + " users(id,full_name,email,password_hash,role,verified,created_at)"
                  + " VALUES(?,?,?,?,'USER',true,?)",
              uid,
              "[MẪU] " + names[u],
              String.format("demo%02d@student.example.invalid", u + 1),
              PasswordHasher.hash(password),
              Timestamp.from(now.minusSeconds(864000)));
          execute(c, "INSERT INTO wallets(account_id,balance) VALUES(?,?)", uid, CREDIT);
          ledger(
              c,
              uid,
              "ADJUSTMENT",
              "[MẪU] Số dư minh họa, không phải tiền thật",
              CREDIT,
              PREFIX + "credit-" + u,
              admin,
              now.minusSeconds(800000));
        }
        int paid = 0;
        for (int day = -1; day <= 7; day++) {
          for (int court = 0; court < courts.size(); court++) {
            int start =
                day < 0
                    ? 18
                    : day == 0
                        ? Math.max(16 + court % 2, currentHour + 1)
                        : 8 + ((day + court) % 6) * 2;
            int duration = 1 + court % 2;
            if (start + duration > 21) continue;
            String uid = PREFIX + "user-" + Math.floorMod(day + court, names.length);
            String id = PREFIX + "booking-" + day + "-" + court;
            long total = price * duration;
            Instant created = now.minusSeconds(172800).plusSeconds(paid * 120L);
            execute(
                c,
                "INSERT INTO"
                    + " bookings(id,public_id,account_id,court_id,play_date,start_hour,duration,hourly_price,total,status,created_at,expires_at,paid_at,request_key)"
                    + " VALUES(?,?,?,?,?,?,?,?,?,'PAID',?,?,?,?)",
                id,
                String.format(
                    "DEMO-%s-%02d", today.plusDays(day).toString().replace("-", ""), court + 1),
                uid,
                courts.get(court),
                today.plusDays(day),
                start,
                duration,
                price,
                total,
                Timestamp.from(created),
                Timestamp.from(created.plusSeconds(300)),
                Timestamp.from(created.plusSeconds(60)),
                id);
            for (int hour = start; hour < start + duration; hour++)
              execute(
                  c,
                  "INSERT INTO booking_slots(booking_id,court_id,play_date,start_hour)"
                      + " VALUES(?,?,?,?)",
                  id,
                  courts.get(court),
                  today.plusDays(day),
                  hour);
            execute(c, "UPDATE wallets SET balance=balance-? WHERE account_id=?", total, uid);
            ledger(
                c,
                uid,
                "BOOKING_PAYMENT",
                "[MẪU] Thanh toán sân " + (court + 1),
                -total,
                id,
                admin,
                created.plusSeconds(60));
            execute(
                c,
                "INSERT INTO tickets(id,booking_id,token,created_at) VALUES(?,?,?,?)",
                PREFIX + "ticket-" + day + "-" + court,
                id,
                SecureTokenGenerator.token(),
                Timestamp.from(created.plusSeconds(60)));
            paid++;
          }
        }
        for (int i = 0; i < 2; i++) {
          execute(
              c,
              "INSERT INTO"
                  + " bookings(id,public_id,account_id,court_id,play_date,start_hour,duration,hourly_price,total,status,created_at,expires_at,request_key,cancel_reason)"
                  + " VALUES(?,?,?,?,?,6,1,?,?,'CANCELLED',?,?,?,?)",
              PREFIX + "cancel-" + i,
              "DEMO-CANCEL-" + (i + 1),
              PREFIX + "user-" + i,
              courts.get(i),
              today.plusDays(1),
              price,
              price,
              Timestamp.from(now.minusSeconds(3600)),
              Timestamp.from(now.minusSeconds(3300)),
              PREFIX + "cancel-" + i,
              "[MẪU] Hết hạn giữ sân 5 phút");
        }
        if (scalar(
                c,
                "SELECT count(*) FROM wallets w WHERE w.account_id LIKE ? AND w.balance<>(SELECT"
                    + " coalesce(sum(t.delta_balance),0) FROM wallet_transactions t WHERE"
                    + " t.account_id=w.account_id)",
                PREFIX + "%")
            != 0) throw new IllegalStateException("Demo wallet reconciliation failed.");
        c.commit();
        System.out.println(
            "Demo dataset committed: 6 sample users, "
                + paid
                + " paid bookings, 2 cancelled bookings, "
                + paid
                + " tickets. No real payments.");
      } catch (Exception error) {
        c.rollback();
        throw error;
      }
    }
  }

  private static void ledger(
      Connection c,
      String uid,
      String type,
      String label,
      long amount,
      String reference,
      String admin,
      Instant time)
      throws SQLException {
    execute(
        c,
        "INSERT INTO"
            + " wallet_transactions(id,account_id,type,label,amount,delta_balance,reference,actor_id,reason,request_key,created_at)"
            + " VALUES(?,?,?,?,?,?,?,?,?,?,?)",
        SecureTokenGenerator.id(),
        uid,
        type,
        label,
        amount,
        amount,
        reference,
        admin,
        "Dữ liệu mẫu theo yêu cầu; không phải giao dịch thật",
        reference,
        Timestamp.from(time));
  }

  private static void execute(Connection c, String sql, Object... args) throws SQLException {
    try (PreparedStatement s = c.prepareStatement(sql)) {
      for (int i = 0; i < args.length; i++) s.setObject(i + 1, args[i]);
      s.execute();
    }
  }

  private static long scalar(Connection c, String sql, String arg) throws SQLException {
    try (PreparedStatement s = c.prepareStatement(sql)) {
      s.setString(1, arg);
      try (ResultSet r = s.executeQuery()) {
        r.next();
        return r.getLong(1);
      }
    }
  }
}
