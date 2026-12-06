package com.ducky.booking.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.ducky.booking.config.DatabaseConnection;
import com.ducky.booking.dao.JdbcTransactionManager;
import java.sql.*;
import org.junit.jupiter.api.Test;

class TransactionSchemaIT extends DatabaseFixture {
  @Test
  void readsAndWritesSelectSchemaEvenWhenSessionSearchPathIsLost() throws Exception {
    DatabaseConnection pooled =
        new DatabaseConnection() {
          @Override
          public Connection open() throws SQLException {
            Connection c = super.open();
            c.setSchema("public");
            return c;
          }
        };
    JdbcTransactionManager tx = new JdbcTransactionManager(pooled);
    long count =
        tx.read(
            c -> {
              try (Statement s = c.createStatement();
                  ResultSet r = s.executeQuery("SELECT count(*) FROM users")) {
                r.next();
                return r.getLong(1);
              }
            });
    assertEquals(3, count);
    tx.transaction(
        c -> {
          try (PreparedStatement s =
              c.prepareStatement("UPDATE users SET full_name=? WHERE id=?")) {
            s.setString(1, "Schema regression");
            s.setString(2, alice);
            assertEquals(1, s.executeUpdate());
          }
          return null;
        });
    assertEquals(1, scalar("SELECT count(*) FROM users WHERE full_name='Schema regression'"));
  }
}
