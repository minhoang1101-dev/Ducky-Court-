package com.ducky.booking.integration.qr;

public interface QrCodeGenerator {
  byte[] png(String content);
}
