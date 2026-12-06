package com.ducky.booking.controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet({
  "/auth/verify-email",
  "/api/auth/verification",
  "/api/auth/verify-email",
  "/api/auth/resend"
})
public final class VerifyEmailServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res)
      throws ServletException, IOException {
    if (req.getServletPath().equals("/auth/verify-email")) {
      view(req, res, "auth/verify-email");
      return;
    }
    if (!req.getServletPath().equals("/api/auth/verification")) {
      methodNotAllowed(req, res);
      return;
    }
    Object id = req.getSession().getAttribute(REGISTRATION_ID);
    json(req, res, id == null ? null : app().auth().pending(id.toString()));
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
    if (req.getServletPath().equals("/api/auth/resend")) {
      body(req);
      json(req, res, app().auth().resend(registration(req)));
    } else if (req.getServletPath().equals("/api/auth/verify-email")) {
      Map<String, Object> input = body(req);
      Map<String, Object> user = app().auth().verify(registration(req), text(input, "code"));
      signedIn(req, user);
      json(req, res, user);
    } else methodNotAllowed(req, res);
  }
}
