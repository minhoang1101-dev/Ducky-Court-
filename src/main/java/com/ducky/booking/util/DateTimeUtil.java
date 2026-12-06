package com.ducky.booking.util;

import java.time.*;

public final class DateTimeUtil {
  public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

  private DateTimeUtil() {}

  public static LocalDate today() {
    return LocalDate.now(ZONE);
  }

  public static Instant now() {
    return Instant.now();
  }
}
