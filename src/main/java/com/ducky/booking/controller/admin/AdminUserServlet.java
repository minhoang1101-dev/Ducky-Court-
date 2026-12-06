package com.ducky.booking.controller.admin;

import com.ducky.booking.controller.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.*;

@WebServlet({
  "/admin/users",
  "/api/admin/users",
  "/api/admin/users/wallet",
  "/api/admin/users/adjust"
})
public final class AdminUserServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res)
      throws ServletException, IOException {
    switch (req.getServletPath()) {
      case "/admin/users" -> view(req, res, "admin/users");
      case "/api/admin/users" ->
          json(req, res, app().users().search(Objects.toString(req.getParameter("q"), "")));
      case "/api/admin/users/wallet" ->
          json(req, res, app().wallet().get(parameter(req, "userId")));
      default -> methodNotAllowed(req, res);
    }
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
    if (!req.getServletPath().equals("/api/admin/users/adjust")) {
      methodNotAllowed(req, res);
      return;
    }
    Map<String, Object> input = body(req);
    json(
        req,
        res,
        app()
            .wallet()
            .adjust(
                uid(req),
                text(input, "userId"),
                amount(input, "amount"),
                text(input, "reason"),
                text(input, "requestKey")));
  }
}
