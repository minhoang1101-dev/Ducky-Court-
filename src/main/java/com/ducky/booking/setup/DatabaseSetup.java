package com.ducky.booking.setup;

import com.ducky.booking.config.AppConfig;
import com.ducky.booking.config.DatabaseConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;

/** Explicit setup command; application startup never drops or migrates existing tables. */
public final class DatabaseSetup {
  public static void main(String[] args) throws Exception {
    AppConfig config = new AppConfig();
    try (Connection connection = new DatabaseConnection(config).open()) {
      if (args.length == 0 || !"--initialize".equals(args[0])) {
        try (var statement = connection.createStatement();
            var result = statement.executeQuery("SELECT 1")) {
          if (result.next()) System.out.println("PostgreSQL connection OK. No data changed.");
        }
        return;
      }
      String schema = config.get("DATABASE_SCHEMA", "public");
      if (!schema.matches("[A-Za-z_][A-Za-z0-9_]*"))
        throw new IllegalArgumentException("Invalid schema name");
      connection.setAutoCommit(false);
      try (var statement = connection.createStatement()) {
        statement.execute("CREATE SCHEMA IF NOT EXISTS \"" + schema + "\"");
        statement.execute("SET search_path TO \"" + schema + "\"");
        for (String file : new String[] {"01_schema.sql", "02_indexes.sql", "03_seed.sql"}) {
          statement.execute(Files.readString(Path.of("database", file)));
        }
        connection.commit();
        System.out.println("Schema initialized. Existing data preserved.");
      } catch (Exception error) {
        connection.rollback();
        throw error;
      }
    }
  }
}
