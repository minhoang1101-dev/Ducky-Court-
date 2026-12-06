package com.ducky.booking.integration;

import com.ducky.booking.config.*;
import com.ducky.booking.security.PasswordHasher;
import java.nio.file.*;
import java.sql.*;
import java.util.*;
import org.junit.jupiter.api.*;

public abstract class DatabaseFixture {
  protected AppContext app;
  protected String alice = "test-alice", bob = "test-bob", admin = "test-admin";
  private String schema;

  @BeforeEach
  void database() throws Exception {
    String url = System.getenv("TEST_DATABASE_URL");
    Assumptions.assumeTrue(
        url != null && !url.isBlank(),
        "Set TEST_DATABASE_URL for real PostgreSQL integration tests");
    schema = "ducky_it_" + UUID.randomUUID().toString().replace("-", "");
    System.setProperty("DATABASE_URL", url);
    System.setProperty(
        "DATABASE_USER", Objects.toString(System.getenv("TEST_DATABASE_USER"), "ducky_test"));
    System.setProperty(
        "DATABASE_PASSWORD", Objects.toString(System.getenv("TEST_DATABASE_PASSWORD"), ""));
    System.setProperty("DATABASE_SCHEMA", schema);
    System.setProperty("HOURLY_PRICE", "60000");
    System.setProperty("BANK_BIN", "970436");
    System.setProperty("BANK_ACCOUNT", "123456789");
    System.setProperty("BANK_NAME", "TEST ONLY");
    try (Connection c = new DatabaseConnection().open();
        var st = c.createStatement()) {
      st.execute("CREATE SCHEMA \"" + schema + "\"");
      st.execute("SET search_path TO \"" + schema + "\"");
      for (String file : List.of("01_schema.sql", "02_indexes.sql", "03_seed.sql"))
        st.execute(Files.readString(Path.of("database", file)));
      try (var p =
          c.prepareStatement(
              "INSERT INTO users(id,full_name,email,phone,password_hash,role,verified)"
                  + " VALUES(?,?,?,?,?,?,true)")) {
        for (String id : List.of(alice, bob, admin)) {
          p.setString(1, id);
          p.setString(2, id);
          p.setString(3, id + "@student.vgu.edu.vn");
          p.setString(4, "0901234567");
          p.setString(5, PasswordHasher.hash("TestingPassword123!"));
          p.setString(6, id.equals(admin) ? "ADMIN" : "USER");
          p.executeUpdate();
        }
      }
      st.execute(Files.readString(Path.of("src/test/resources/fixtures.sql")));
    }
    app = new AppContext(new AppConfig());
    app.seedCourts();
  }

  @AfterEach
  void cleanup() throws Exception {
    if (app != null) app.close();
    if (schema == null) return;
    if (!schema.matches("ducky_it_[a-f0-9]{32}"))
      throw new IllegalStateException("Unsafe test schema");
    try (Connection c = new DatabaseConnection().open();
        var st = c.createStatement()) {
      st.execute("DROP SCHEMA \"" + schema + "\" CASCADE");
    }
    for (String key :
        List.of(
            "DATABASE_URL",
            "DATABASE_USER",
            "DATABASE_PASSWORD",
            "DATABASE_SCHEMA",
            "HOURLY_PRICE",
            "BANK_BIN",
            "BANK_ACCOUNT",
            "BANK_NAME")) System.clearProperty(key);
  }

  protected long scalar(String sql) throws Exception {
    try (Connection c = new DatabaseConnection().open();
        var st = c.createStatement();
        var r = st.executeQuery(sql)) {
      r.next();
      return r.getLong(1);
    }
  }

  protected void sql(String sql) throws Exception {
    try (Connection c = new DatabaseConnection().open();
        var st = c.createStatement()) {
      st.execute(sql);
    }
  }

  protected Map<String, Object> selection() throws Exception {
    String court;
    try (Connection c = new DatabaseConnection().open();
        var st = c.createStatement();
        var r = st.executeQuery("SELECT id FROM courts ORDER BY code LIMIT 1")) {
      r.next();
      court = r.getString(1);
    }
    return Map.of(
        "courtId",
        court,
        "playDate",
        java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(1).toString(),
        "startHour",
        18,
        "duration",
        2,
        "requestKey",
        UUID.randomUUID().toString());
  }
}
