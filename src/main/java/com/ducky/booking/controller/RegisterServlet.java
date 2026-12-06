package com.ducky.booking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet({"/auth/register", "/api/auth/register"})
public final class RegisterServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res)
      throws ServletException, IOException {
    if (req.getServletPath().startsWith("/api/")) {
      methodNotAllowed(req, res);
      return;
    }
    view(req, res, "auth/register");
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
    Map<String, Object> pending = app().auth().register(body(req));
    if (Boolean.TRUE.equals(pending.get("verified"))) signedIn(req, pending);
    else req.getSession().setAttribute(REGISTRATION_ID, pending.get("id").toString());
    json(req, res, pending);
  }
}
