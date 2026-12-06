package com.ducky.booking.dto;

import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.validation.BookingValidator;
import java.time.LocalDate;
import java.util.Map;

public record BookingForm(
    String courtId, LocalDate playDate, int startHour, int duration, String requestKey) {
  public static BookingForm from(Map<String, Object> input) {
    try {
      String court = String.valueOf(input.getOrDefault("courtId", "")).trim();
      LocalDate date = BookingValidator.date(String.valueOf(input.getOrDefault("playDate", "")));
      int start = new java.math.BigDecimal(String.valueOf(input.get("startHour"))).intValueExact(),
          duration =
              new java.math.BigDecimal(String.valueOf(input.get("duration"))).intValueExact();
      String key = input.get("requestKey") == null ? null : String.valueOf(input.get("requestKey"));
      if (court.isBlank() || (key != null && (key.isBlank() || key.length() > 120)))
        throw new IllegalArgumentException();
      BookingValidator.slot(date, start, duration);
      return new BookingForm(court, date, start, duration, key);
    } catch (BusinessException e) {
      throw e;
    } catch (RuntimeException e) {
      throw new BusinessException("Thông tin ngày, sân, giờ hoặc thời lượng không hợp lệ.");
    }
  }
}
