package com.ducky.booking.integration;

import static org.junit.jupiter.api.Assertions.*;
import com.ducky.booking.integration.qr.ZxingQrCodeGenerator;
import com.google.zxing.*;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class TicketQrTest {
  @Test
  void generatedTicketImagePreservesTokenAndImageSize() throws Exception {
    String token = "ticket-test-token_ABC-123";
    var image = ImageIO.read(new ByteArrayInputStream(new ZxingQrCodeGenerator().png(token)));
    assertNotNull(image);
    assertEquals(384, image.getWidth());
    assertEquals(384, image.getHeight());
    var bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)));
    assertEquals(token, new MultiFormatReader().decode(bitmap).getText());
  }
}
