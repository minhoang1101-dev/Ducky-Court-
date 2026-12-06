package com.ducky.booking.validation;

import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.util.DateTimeUtil;
import java.time.*;
import java.util.*;

public final class BookingValidator {
  private BookingValidator() {}

  public static LocalDate date(String value) {
    try {
      LocalDate d = LocalDate.parse(value);
      LocalDate today = DateTimeUtil.today();
      if (d.isBefore(today) || d.isAfter(today.plusDays(7)))
        throw new BusinessException("Chọn ngày từ hôm nay đến 7 ngày tới.");
      return d;
    } catch (java.time.format.DateTimeParseException e) {
      throw new BusinessException("Ngày không hợp lệ.");
    }
  }

  public static void slot(LocalDate date, int start, int duration) {
    if (start < 6 || duration < 1 || duration > 15 || start + duration > 21)
      throw new BusinessException("Chọn các giờ liên tiếp trong khung 06:00–21:00.");
    if (date.atTime(start, 0)
        .atZone(DateTimeUtil.ZONE)
        .toInstant()
        .isBefore(Instant.now()))
      throw new BusinessException("Giờ bắt đầu phải ở tương lai.");
  }
}
