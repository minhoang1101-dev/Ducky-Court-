package com.ducky.booking.service;

import com.ducky.booking.config.AppConfig;
import com.ducky.booking.dao.*;
import com.ducky.booking.dto.BookingForm;
import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.model.Booking;
import com.ducky.booking.model.Wallet;
import com.ducky.booking.security.SecureTokenGenerator;
import java.time.*;
import java.util.*;

public final class BookingService extends ServiceSupport {
  private final JdbcTransactionManager tx;
  private final AppConfig config;
  private final BookingDao bookings = new BookingDao();
  private final CourtDao courts = new CourtDao();
  private final BookingSlotDao slots = new BookingSlotDao();
  private final WalletDao wallets = new WalletDao();
  private final WalletTransactionDao ledger = new WalletTransactionDao();
  private final TicketDao tickets = new TicketDao();

  public BookingService(JdbcTransactionManager tx, AppConfig config) {
    this.tx = tx;
    this.config = config;
  }

  public Map<String, Object> hold(String uid, Map<String, Object> input) {
    BookingForm form = BookingForm.from(input);
    return tx.transaction(
        c -> {
          requireUser(c, uid);
          found(courts.lock(c, form.courtId()));
          Map<String, Object> previous = bookings.byKey(c, uid, form.requestKey());
          if (previous != null) {
            if (!form.courtId().equals(previous.get("courtId"))
                || !form.playDate().toString().equals(previous.get("playDate"))
                || num(previous, "startHour") != form.startHour()
                || num(previous, "duration") != form.duration())
              throw new BusinessException("Mã yêu cầu đã dùng cho lượt đặt khác.");
            return previous;
          }
          bookings.expire(c);
          com.ducky.booking.validation.BookingValidator.slot(
              form.playDate(), form.startHour(), form.duration());
          if (slots.occupied(
              c,
              form.courtId(),
              form.playDate(),
              form.startHour(),
              form.startHour() + form.duration()))
            throw new BusinessException(
                "SLOT_CONFLICT", "Khung giờ vừa được người khác giữ. Vui lòng chọn lại.", 409);
          long price = config.number("HOURLY_PRICE", 60000);
          if (price <= 0 || price > 1000000000L)
            throw new IllegalStateException("Invalid hourly price");
          String id = SecureTokenGenerator.id();
          bookings.insert(
              c,
              id,
              uid,
              form.courtId(),
              form.playDate(),
              form.startHour(),
              form.duration(),
              price,
              form.requestKey());
          slots.insert(c, id, form.courtId(), form.playDate(), form.startHour(), form.duration());
          return bookings.find(c, id, false);
        });
  }

  public Map<String, Object> pay(String uid, String id) {
    return tx.transaction(
        c -> {
          requireUser(c, uid);
          Map<String, Object> row = owned(bookings.find(c, id, true), uid);
          Booking booking = Booking.from(row);
          if (booking.paid()) return row;
          if (!booking.payableAt(Instant.now())) throw expired();
          Wallet wallet = Wallet.from(found(wallets.get(c, uid, true)));
          // Recheck after a competing wallet operation releases its row lock.
          if (!booking.payableAt(Instant.now())) throw expired();
          if (wallet.available() < booking.total())
            throw new BusinessException(
                "INSUFFICIENT_BALANCE", "Số dư khả dụng chưa đủ để thanh toán.", 409);
          wallets.change(c, uid, -booking.total(), 0);
          ledger.add(
              c,
              uid,
              "BOOKING_PAYMENT",
              "Thanh toán " + row.get("courtName"),
              -booking.total(),
              0,
              String.valueOf(row.get("publicId")),
              uid,
              null,
              null);
          bookings.paid(c, id);
          tickets.create(c, id);
          return bookings.find(c, id, false);
        });
  }

  private BusinessException expired() {
    return new BusinessException(
        "BOOKING_EXPIRED", "Lượt giữ sân đã hết hạn. Ví chưa bị trừ tiền.", 409);
  }

  public List<Map<String, Object>> history(String uid) {
    return tx.transaction(
        c -> {
          requireUser(c, uid);
          bookings.expire(c);
          return bookings.history(c, uid);
        });
  }

  public Map<String, Object> detail(String uid, String id) {
    return tx.transaction(
        c -> {
          requireUser(c, uid);
          bookings.expire(c);
          return owned(bookings.find(c, id, false), uid);
        });
  }

  public void cleanup() {
    tx.transaction(
        c -> {
          bookings.expire(c);
          return null;
        });
  }

  public void expire() {
    cleanup();
  }
}
