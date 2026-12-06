package com.ducky.booking.util;

import com.ducky.booking.exception.BusinessException;
import java.math.BigDecimal;

public final class MoneyUtil {
  private MoneyUtil() {}

  public static long parse(Object value) {
    try {
      long n = new BigDecimal(String.valueOf(value)).longValueExact();
      if (n <= 0 || n > 1000000000L) throw new ArithmeticException();
      return n;
    } catch (RuntimeException e) {
      throw new BusinessException("Số tiền phải là số nguyên VND từ 1 đến 1.000.000.000.");
    }
  }
}
