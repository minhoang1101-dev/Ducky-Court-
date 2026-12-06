package com.ducky.booking.validation;

import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.util.MoneyUtil;

public final class WalletValidator {
  private WalletValidator() {}

  public static long amount(Object value) {
    return MoneyUtil.parse(value);
  }

  public static void recipient(String bank, String number, String name) {
    if (bank.isBlank()
        || bank.length() > 40
        || !number.matches("[A-Za-z0-9 -]{4,34}")
        || name.isBlank()
        || name.length() > 160)
      throw new BusinessException("Vui lòng kiểm tra thông tin tài khoản nhận.");
  }
}
