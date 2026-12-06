package com.ducky.booking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet({"/wallet", "/api/wallet"})
public final class WalletServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res)
      throws ServletException, IOException {
    if (req.getServletPath().equals("/wallet")) view(req, res, "wallet");
    else json(req, res, app().wallet().get(uid(req)));
  }
}
