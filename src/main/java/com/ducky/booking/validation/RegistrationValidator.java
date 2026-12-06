package com.ducky.booking.validation;

import com.ducky.booking.config.AppConfig;
import com.ducky.booking.exception.BusinessException;
import java.util.*;

public final class RegistrationValidator {
  private RegistrationValidator() {}

  public static void check(Map<String, Object> data, AppConfig config) {
    String name = String.valueOf(data.getOrDefault("fullName", "")).trim(),
        email = String.valueOf(data.getOrDefault("email", "")).trim().toLowerCase(Locale.ROOT),
        phone = String.valueOf(data.getOrDefault("phone", "")).trim(),
        password = String.valueOf(data.getOrDefault("password", ""));
    if (name.length() < 2
        || name.length() > 120
        || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")
        || email.length() > 254
        || !phone.matches("[+0-9 ()-]{8,30}"))
      throw new BusinessException("Vui lòng kiểm tra họ tên, email và số điện thoại.");
    if (password.length() < 8 || password.length() > 128)
      throw new BusinessException("Mật khẩu cần từ 8 đến 128 ký tự.");
    if (data.containsKey("confirmPassword") && !password.equals(data.get("confirmPassword")))
      throw new BusinessException("Mật khẩu nhập lại chưa khớp.");
  }
}
