package com.ducky.booking.exception;

public class DataAccessException extends RuntimeException {
  public DataAccessException(Throwable cause) {
    super("Không thể xử lý dữ liệu. Vui lòng thử lại.", cause);
  }
}
