package com.ducky.booking.controller;

import com.ducky.booking.exception.BusinessException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet({"/auth/login", "/api/auth/login"})
public final class LoginServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res)
      throws ServletException, IOException {
    if (req.getServletPath().startsWith("/api/")) {
      methodNotAllowed(req, res);
      return;
    }
    view(req, res, "auth/login");
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
    Map<String, Object> input = body(req);
    Map<String, Object> user;
    try {
      user = app().auth().login(text(input, "email"), password(input));
    } catch (BusinessException failure) {
      if (!"EMAIL_UNVERIFIED".equals(failure.getCode())) throw failure;
      Map<String, Object> pending =
          app().auth().resumeVerification(text(input, "email"), password(input));
      HttpSession session = req.getSession();
      req.changeSessionId();
      session.removeAttribute(USER_ID);
      session.setAttribute(REGISTRATION_ID, pending.get("id"));
      json(req, res, Map.of("verificationRequired", true));
      return;
    }
    signedIn(req, user);
    json(req, res, user);
  }
}
