package com.ducky.booking.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;

class BookingConcurrencyIT extends DatabaseFixture {
  @Test
  void onlyOneCompetitorHoldsTheSameHours() throws Exception {
    Map<String, Object> form = selection();
    var gate = new CountDownLatch(1);
    try (var pool = Executors.newVirtualThreadPerTaskExecutor()) {
      var tasks = new ArrayList<Future<Boolean>>();
      for (String id : List.of(alice, bob))
        tasks.add(
            pool.submit(
                () -> {
                  gate.await();
                  try {
                    app.bookings().hold(id, form);
                    return true;
                  } catch (com.ducky.booking.exception.BusinessException e) {
                    return false;
                  }
                }));
      gate.countDown();
      int successes = 0;
      for (var task : tasks) if (task.get(20, TimeUnit.SECONDS)) successes++;
      assertEquals(1, successes);
      assertEquals(2, scalar("SELECT count(*) FROM booking_slots"));
    }
  }
}
