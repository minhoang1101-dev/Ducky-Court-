package com.ducky.booking.service;

import com.ducky.booking.exception.BusinessException;
import java.time.*;
import java.util.*;

public abstract class ServiceSupport {
  protected static void requireAdmin(java.sql.Connection c, String id)
      throws java.sql.SQLException {
    Map<String, Object> u = new com.ducky.booking.dao.UserDao().find(c, id);
    if (u == null || !Boolean.TRUE.equals(u.get("verified")) || !"ADMIN".equals(u.get("role")))
      throw new BusinessException(
          "FORBIDDEN", "Chỉ quản trị viên được thực hiện thao tác này.", 403);
  }

  protected static Map<String, Object> found(Map<String, Object> row) {
    if (row == null) throw new BusinessException("NOT_FOUND", "Không tìm thấy dữ liệu.", 404);
    return row;
  }

  protected static Map<String, Object> owned(Map<String, Object> row, String uid) {
    found(row);
    if (!Objects.equals(row.get("accountId"), uid))
      throw new BusinessException("NOT_FOUND", "Không tìm thấy dữ liệu của bạn.", 404);
    return row;
  }

  protected static String text(Map<String, Object> data, String key) {
    Object v = data.get(key);
    return v == null ? "" : String.valueOf(v).trim();
  }

  protected static String key(Map<String, Object> data) {
    String k = text(data, "requestKey");
    if (k.length() > 120) throw new BusinessException("Mã yêu cầu quá dài.");
    return k.isBlank() ? null : k;
  }

  protected static long num(Map<String, Object> row, String key) {
    return ((Number) row.get(key)).longValue();
  }

  protected static Instant instant(Map<String, Object> row, String key) {
    return Instant.parse(String.valueOf(row.get(key)));
  }

  protected static Map<String, Object> publicUser(Map<String, Object> row) {
    if (row == null) return null;
    Map<String, Object> out =
        new com.ducky.booking.dto.SessionUser(com.ducky.booking.model.User.from(row)).toMap();
    for (String field : List.of("balance", "reserved", "available"))
      if (row.containsKey(field)) out.put(field, row.get(field));
    return out;
  }

  protected static void requireUser(java.sql.Connection c, String id) throws java.sql.SQLException {
    Map<String, Object> u = new com.ducky.booking.dao.UserDao().find(c, id);
    if (u == null || !Boolean.TRUE.equals(u.get("verified")))
      throw new BusinessException(
          "AUTH_REQUIRED", "Bạn cần đăng nhập bằng tài khoản đã xác minh.", 401);
  }
}
