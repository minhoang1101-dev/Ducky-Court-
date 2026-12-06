package com.ducky.booking.controller.admin;

import com.ducky.booking.controller.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet({"/admin/check-in", "/api/admin/check-in"})
public final class AdminCheckInServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res)
      throws ServletException, IOException {
    if (req.getServletPath().startsWith("/api/")) {
      methodNotAllowed(req, res);
      return;
    }
    view(req, res, "admin/check-in");
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
    json(req, res, app().tickets().check(text(body(req), "token")));
  }
}
