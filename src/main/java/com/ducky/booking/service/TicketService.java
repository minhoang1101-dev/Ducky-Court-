package com.ducky.booking.service;

import com.ducky.booking.dao.*;
import com.ducky.booking.dto.TicketDetails;
import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.model.Ticket;
import java.util.*;

public final class TicketService extends ServiceSupport {
  private final JdbcTransactionManager tx;
  private final BookingDao bookings = new BookingDao();
  private final TicketDao tickets = new TicketDao();

  public TicketService(JdbcTransactionManager tx) {
    this.tx = tx;
  }

  public Map<String, Object> get(String uid, String id) {
    return tx.read(
        c -> {
          requireUser(c, uid);
          Map<String, Object> b = owned(bookings.find(c, id, false), uid);
          if (!"PAID".equals(b.get("status")))
            throw new BusinessException("Chỉ lượt đã thanh toán mới có vé.");
          return new TicketDetails(
                  b, new Ticket(String.valueOf(found(tickets.forBooking(c, id)).get("token"))))
              .toMap();
        });
  }

  public Map<String, Object> check(String raw) {
    String token = raw == null ? "" : raw.trim();
    if (token.startsWith("DUCKY:")) token = token.substring(6);
    final Ticket ticket;
    try {
      ticket = new Ticket(token);
    } catch (IllegalArgumentException e) {
      throw new BusinessException("Vé QR không hợp lệ.");
    }
    return tx.transaction(
        c -> {
          Map<String, Object> row = found(tickets.byToken(c, ticket.token()));
          Map<String, Object> booking =
              found(bookings.find(c, String.valueOf(row.get("bookingId")), false));
          if (!"PAID".equals(booking.get("status")))
            throw new BusinessException("Vé không thuộc lượt đã thanh toán.");
          tickets.scan(c, ticket.token());
          return new TicketDetails(booking, ticket).toMap();
        });
  }
}
