package com.ducky.booking.integration.qr;

import com.google.zxing.*;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import java.io.*;

public final class ZxingQrCodeGenerator implements QrCodeGenerator {
  public byte[] png(String content) {
    try {
      ByteArrayOutputStream out = new ByteArrayOutputStream();
      MatrixToImageWriter.writeToStream(
          new MultiFormatWriter().encode(content, BarcodeFormat.QR_CODE, 384, 384), "PNG", out);
      return out.toByteArray();
    } catch (Exception e) {
      throw new IllegalStateException("Không thể tạo ảnh QR.", e);
    }
  }
}
