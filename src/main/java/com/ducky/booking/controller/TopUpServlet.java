package com.ducky.booking.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet({"/api/wallet/topups", "/api/wallet/topups/report"})
public final class TopUpServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
    if (!req.getServletPath().equals("/api/wallet/topups")) {
      methodNotAllowed(req, res);
      return;
    }
    json(req, res, app().wallet().get(uid(req)).get("topups"));
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
    Map<String, Object> input = body(req);
    if (req.getServletPath().endsWith("/report"))
      json(req, res, app().topups().report(uid(req), text(input, "id")));
    else
      json(
          req,
          res,
          app()
              .topups()
              .create(
                  uid(req),
                  amount(input, "amount"),
                  input.containsKey("requestKey") ? text(input, "requestKey") : null));
  }
}
