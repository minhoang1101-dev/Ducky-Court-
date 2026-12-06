package com.ducky.booking.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet({"/auth/logout", "/api/auth/logout"})
public final class LogoutServlet extends BaseServlet {
  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
    HttpSession session = req.getSession(false);
    if (session != null) session.invalidate();
    json(req, res, null);
  }
}
