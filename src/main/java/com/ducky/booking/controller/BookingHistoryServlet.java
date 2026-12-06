package com.ducky.booking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;

@WebServlet({"/bookings/history", "/api/bookings"})
public final class BookingHistoryServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res)
      throws ServletException, IOException {
    if (req.getServletPath().equals("/bookings/history")) {
      view(req, res, "history");
      return;
    }
    String status = Objects.toString(req.getParameter("status"), "");
    String query = Objects.toString(req.getParameter("q"), "").toLowerCase(Locale.ROOT);
    var bookings =
        app().bookings().history(uid(req)).stream()
            .filter(b -> status.isBlank() || status.equals(b.get("status")))
            .filter(
                b ->
                    query.isBlank()
                        || (Objects.toString(b.get("publicId"), "")
                                + " "
                                + Objects.toString(b.get("courtName"), ""))
                            .toLowerCase(Locale.ROOT)
                            .contains(query))
            .toList();
    json(req, res, bookings);
  }
}
