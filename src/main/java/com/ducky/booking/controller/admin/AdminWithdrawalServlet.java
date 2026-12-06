package com.ducky.booking.controller.admin;

import com.ducky.booking.controller.BaseServlet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet({
  "/admin/withdrawals",
  "/api/admin/withdrawals",
  "/api/admin/withdrawals/complete",
  "/api/admin/withdrawals/reject"
})
public final class AdminWithdrawalServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res)
      throws ServletException, IOException {
    switch (req.getServletPath()) {
      case "/admin/withdrawals" -> view(req, res, "admin/withdrawals");
      case "/api/admin/withdrawals" -> json(req, res, app().withdrawals().listAll());
      default -> methodNotAllowed(req, res);
    }
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
    boolean complete = req.getServletPath().equals("/api/admin/withdrawals/complete");
    if (!complete && !req.getServletPath().equals("/api/admin/withdrawals/reject")) {
      methodNotAllowed(req, res);
      return;
    }
    Map<String, Object> input = body(req);
    String reason =
        complete ? java.util.Objects.toString(input.get("reason"), "") : text(input, "reason");
    json(req, res, app().withdrawals().process(uid(req), text(input, "id"), complete, reason));
  }
}
