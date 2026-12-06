package com.ducky.booking.integration;

import static org.junit.jupiter.api.Assertions.*;
import com.ducky.booking.config.DatabaseConnection;
import com.ducky.booking.dao.*;
import com.ducky.booking.security.PasswordHasher;
import java.nio.file.*;
import org.junit.jupiter.api.Test;

class LegacyCleanupTest extends DatabaseFixture {
  @Test
  void newAdministratorHasNoWalletButRemainsSearchableAndCanLogin() throws Exception {
    new JdbcTransactionManager(new DatabaseConnection()).transaction(c -> {
      new UserDao().insert(c, "extra-admin", "Test Administrator", "extra-admin@example.invalid",
          null, PasswordHasher.hash("AdminTesting123!"), "ADMIN", true);
      return null;
    });
    assertEquals(0, scalar("SELECT count(*) FROM wallets WHERE account_id='extra-admin'"));
    assertEquals("ADMIN", app.auth().login("extra-admin@example.invalid", "AdminTesting123!").get("role"));
    assertEquals(1, app.users().search("extra-admin@example.invalid").size());
    assertEquals(2, scalar("SELECT count(*) FROM wallets"));
  }

  @Test
  void removesLegacyColumnWithoutDeletingUsersAndCanRunTwice() throws Exception {
    String schema = System.getProperty("DATABASE_SCHEMA");
    assertTrue(schema.matches("ducky_it_[a-f0-9]{32}"));
    sql("ALTER TABLE users ADD COLUMN student_id text; UPDATE users SET student_id='legacy-test'");
    String migration = Files.readString(Path.of("database/migrations/007_drop_legacy_student_column.sql"))
        .replace("SET LOCAL search_path TO ducky_booking", "SET LOCAL search_path TO " + schema);
    sql(migration); sql(migration);
    assertEquals(0, scalar("SELECT count(*) FROM information_schema.columns WHERE table_schema=current_schema() AND table_name='users' AND column_name='student_id'"));
    assertEquals(3, scalar("SELECT count(*) FROM users"));
    assertEquals(2, scalar("SELECT count(*) FROM wallets"));
    assertNotNull(app.auth().login("test-alice@student.vgu.edu.vn", "TestingPassword123!"));
  }
}
