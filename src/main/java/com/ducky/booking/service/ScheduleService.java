package com.ducky.booking.service;

import com.ducky.booking.config.*;
import com.ducky.booking.dao.*;
import com.ducky.booking.dto.*;
import com.ducky.booking.model.enums.SlotStatus;
import com.ducky.booking.validation.BookingValidator;
import java.time.*;
import java.util.*;

public final class ScheduleService extends ServiceSupport {
  private final JdbcTransactionManager tx;
  private final AppConfig config;
  private final CourtDao courts = new CourtDao();
  private final BookingDao bookings = new BookingDao();

  public ScheduleService(JdbcTransactionManager tx, AppConfig config) {
    this.tx = tx;
    this.config = config;
  }

  public Map<String, Object> config() {
    List<Map<String, Object>> list =
        new DatabaseConnection(config).configured() ? tx.read(c -> courts.list(c)) : List.of();
    return Map.of(
        "hourlyPrice",
        config.number("HOURLY_PRICE", 60000),
        "openHour",
        6,
        "closeHour",
        21,
        "holdSeconds",
        300,
        "refreshSeconds",
        10,
        "courtCount",
        list.size(),
        "courts",
        list,
        "emailVerificationRequired",
        config.bool("EMAIL_VERIFICATION_REQUIRED", false),
        "demoMode",
        config.demoEnabled());
  }

  public Map<String, Object> get(String value, boolean admin) {
    return get(value, admin, null);
  }

  public Map<String, Object> get(String value, boolean admin, String viewerId) {
    LocalDate date = BookingValidator.date(value);
    return tx.transaction(
        c -> {
          bookings.expire(c);
          List<Map<String, Object>> courtList = courts.list(c),
              occupied = bookings.occupied(c, date, admin),
              slots = new ArrayList<>();
          for (Map<String, Object> court : courtList)
            for (int hour = 6; hour < 21; hour++) {
              Map<String, Object> details = Map.of();
              for (Map<String, Object> taken : occupied)
                if (Objects.equals(taken.get("courtId"), court.get("id"))
                    && num(taken, "startHour") == hour) {
                  details = taken;
                  break;
                }
              PublicScheduleSlot slot =
                  new PublicScheduleSlot(
                      (String) court.get("id"),
                      hour,
                      SlotStatus.valueOf(String.valueOf(details.getOrDefault("status", "FREE"))));
              Map<String, Object> output = new LinkedHashMap<>(
                  admin ? new AdminScheduleSlot(slot, details).toMap() : slot.toMap());
              output.put("isOwn", viewerId != null && viewerId.equals(details.get("accountId")));
              if (Boolean.TRUE.equals(output.get("isOwn")))
                output.put("bookingId", details.get("bookingId"));
              slots.add(output);
            }
          return Map.of(
              "date",
              date.toString(),
              "courts",
              courtList,
              "slots",
              slots,
              "serverNow",
              Instant.now().toString());
        });
  }
}
