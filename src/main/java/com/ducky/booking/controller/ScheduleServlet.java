package com.ducky.booking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet({"/schedule", "/api/schedule", "/api/config"})
public final class ScheduleServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res)
      throws ServletException, IOException {
    switch (req.getServletPath()) {
      case "/schedule" -> view(req, res, "schedule");
      case "/api/config" -> json(req, res, app().schedule().config());
      default -> json(req, res, app().schedule().get(parameter(req, "date"), false,
          req.getSession(false) == null ? null : (String) req.getSession(false).getAttribute(USER_ID)));
    }
  }
}
