package com.ducky.booking.integration.qr;

import com.ducky.booking.config.AppConfig;
import com.ducky.booking.exception.BusinessException;

public final class BankTransferQrBuilder {
  private final AppConfig config;

  public BankTransferQrBuilder(AppConfig config) {
    this.config = config;
  }

  public boolean configured() {
    return config.get("BANK_BIN", "").matches("\\d{6}")
        && config.get("BANK_ACCOUNT", "").matches("\\d{6,30}")
        && !config.get("BANK_NAME", "").isBlank();
  }

  public String build(long amount, String reference) {
    if (!configured())
      throw new BusinessException("BANK_NOT_CONFIGURED", "Chưa cấu hình ngân hàng nhận tiền.", 503);
    String bank =
        field("00", config.get("BANK_BIN", "")) + field("01", config.get("BANK_ACCOUNT", ""));
    String merchant = field("00", "A000000727") + field("01", bank) + field("02", "QRIBFTTA");
    String payload =
        field("00", "01")
            + field("01", "12")
            + field("38", merchant)
            + field("53", "704")
            + field("54", String.valueOf(amount))
            + field("58", "VN")
            + field("62", field("08", reference))
            + "6304";
    return payload + crc(payload);
  }

  private String field(String tag, String value) {
    if (value.length() > 99) throw new IllegalArgumentException("QR field too long");
    return tag + String.format("%02d", value.length()) + value;
  }

  private String crc(String value) {
    int crc = 0xffff;
    for (byte b : value.getBytes(java.nio.charset.StandardCharsets.UTF_8)) {
      crc ^= (b & 255) << 8;
      for (int i = 0; i < 8; i++) crc = (crc & 0x8000) != 0 ? (crc << 1) ^ 0x1021 : crc << 1;
      crc &= 0xffff;
    }
    return String.format("%04X", crc);
  }
}
