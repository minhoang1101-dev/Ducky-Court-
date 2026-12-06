package com.ducky.booking.controller;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/api/wallet/withdrawals")
public final class WithdrawalServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
    json(req, res, app().wallet().get(uid(req)).get("withdrawals"));
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
    json(req, res, app().withdrawals().create(uid(req), body(req)));
  }
}
