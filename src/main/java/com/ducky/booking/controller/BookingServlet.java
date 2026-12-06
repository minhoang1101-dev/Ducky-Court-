package com.ducky.booking.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet({"/api/bookings/hold", "/api/bookings/pay", "/api/bookings/detail"})
public final class BookingServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
    if (!req.getServletPath().equals("/api/bookings/detail")) {
      methodNotAllowed(req, res);
      return;
    }
    json(req, res, app().bookings().detail(uid(req), parameter(req, "id")));
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
    Map<String, Object> input = body(req);
    switch (req.getServletPath()) {
      case "/api/bookings/hold" -> json(req, res, app().bookings().hold(uid(req), input));
      case "/api/bookings/pay" -> json(req, res, app().bookings().pay(uid(req), text(input, "id")));
      default -> methodNotAllowed(req, res);
    }
  }
}
