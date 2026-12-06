package com.ducky.booking.config;

import com.ducky.booking.exception.BusinessException;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.*;

public class DatabaseConnection {
  private final AppConfig config;

  public DatabaseConnection() {
    this(new AppConfig());
  }

  public DatabaseConnection(AppConfig config) {
    this.config = config;
  }

  public boolean configured() {
    return !config.get("DATABASE_URL", "").isBlank();
  }

  public void selectTransactionSchema(Connection connection) throws SQLException {
    if (connection.getAutoCommit())
      throw new IllegalStateException("Select the schema inside an explicit transaction.");
    String schema = config.get("DATABASE_SCHEMA", "public");
    if (!schema.matches("[A-Za-z_][A-Za-z0-9_]*"))
      throw new IllegalArgumentException("Invalid database schema");
    // A transaction pool may assign a different PostgreSQL session for every transaction.
    try (Statement statement = connection.createStatement()) {
      statement.execute("SET LOCAL search_path TO \"" + schema + "\"");
    }
  }

  public Connection open() throws SQLException {
    String url = config.get("DATABASE_URL", ""),
        user = config.get("DATABASE_USER", ""),
        password = config.get("DATABASE_PASSWORD", "");
    if (url.isBlank())
      throw new BusinessException(
          "DATABASE_NOT_CONFIGURED", "Chưa cấu hình kết nối PostgreSQL.", 503);
    if (url.startsWith("postgres://") || url.startsWith("postgresql://")) {
      URI uri = URI.create(url);
      if (uri.getUserInfo() != null) {
        String[] parts = uri.getRawUserInfo().split(":", 2);
        user = URLDecoder.decode(parts[0], StandardCharsets.UTF_8);
        if (parts.length == 2) password = URLDecoder.decode(parts[1], StandardCharsets.UTF_8);
      }
      url =
          "jdbc:postgresql://"
              + uri.getHost()
              + ":"
              + (uri.getPort() > 0 ? uri.getPort() : 5432)
              + uri.getRawPath()
              + (uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery());
    }
    if (!url.startsWith("jdbc:postgresql:"))
      throw new BusinessException(
          "DATABASE_NOT_CONFIGURED",
          "DATABASE_URL phải là địa chỉ PostgreSQL hoặc JDBC PostgreSQL.",
          503);
    try {
      Class.forName("org.postgresql.Driver");
    } catch (ClassNotFoundException e) {
      throw new SQLException("PostgreSQL driver unavailable", e);
    }
    java.util.Properties props = new java.util.Properties();
    if (!user.isBlank()) props.setProperty("user", user);
    if (!password.isBlank()) props.setProperty("password", password);
    props.setProperty("connectTimeout", "10");
    props.setProperty("socketTimeout", "30");
    String schema = config.get("DATABASE_SCHEMA", "public");
    if (!schema.matches("[A-Za-z_][A-Za-z0-9_]*"))
      throw new IllegalArgumentException("Invalid database schema");
    props.setProperty("currentSchema", schema);
    return DriverManager.getConnection(url, props);
  }
}
