package com.ducky.booking.controller.admin;

import com.ducky.booking.controller.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet({"/admin/schedule", "/api/admin/schedule"})
public final class AdminScheduleServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res)
      throws ServletException, IOException {
    if (req.getServletPath().startsWith("/api/"))
      json(req, res, app().schedule().get(parameter(req, "date"), true));
    else view(req, res, "admin/schedule");
  }
}
