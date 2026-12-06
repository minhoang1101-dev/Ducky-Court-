package com.ducky.booking.config;

import java.io.*;
import java.util.*;

public class AppConfig {
  private final Properties defaults = new Properties();

  public AppConfig() {
    try (InputStream in = getClass().getResourceAsStream("/application.properties")) {
      if (in != null) defaults.load(in);
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  public String get(String key, String fallback) {
    String value = System.getProperty(key);
    if (value == null) value = System.getenv(key);
    if (value == null) {
      String alias =
          switch (key) {
            case "DATABASE_URL" -> "DB_URL";
            case "DATABASE_USER" -> "DB_USER";
            case "DATABASE_PASSWORD" -> "DB_PASSWORD";
            case "DATABASE_SCHEMA" -> "DB_SCHEMA";
            case "DUCKY_DEMO_ENABLED" -> "DEMO_ENABLED";
            default -> key;
          };
      value = System.getProperty(alias);
      if (value == null) value = System.getenv(alias);
    }
    if (value == null) value = defaults.getProperty(key);
    return value == null || value.isBlank() ? fallback : value.trim();
  }

  public boolean bool(String key, boolean fallback) {
    return Boolean.parseBoolean(get(key, String.valueOf(fallback)));
  }

  public long number(String key, long fallback) {
    return Long.parseLong(get(key, String.valueOf(fallback)));
  }

  public boolean demoEnabled() {
    return bool("DUCKY_DEMO_ENABLED", false);
  }

  public boolean secureCookies() {
    return bool("COOKIE_SECURE", false);
  }
}
