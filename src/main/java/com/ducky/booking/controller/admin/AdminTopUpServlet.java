package com.ducky.booking.controller.admin;

import com.ducky.booking.controller.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet({"/admin/topups", "/api/admin/topups", "/api/admin/topups/approve"})
public final class AdminTopUpServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res)
      throws ServletException, IOException {
    switch (req.getServletPath()) {
      case "/admin/topups" -> view(req, res, "admin/topups");
      case "/api/admin/topups" -> json(req, res, app().topups().listAll());
      default -> methodNotAllowed(req, res);
    }
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
    if (!req.getServletPath().equals("/api/admin/topups/approve")) {
      methodNotAllowed(req, res);
      return;
    }
    json(req, res, app().topups().approve(uid(req), text(body(req), "id")));
  }
}
