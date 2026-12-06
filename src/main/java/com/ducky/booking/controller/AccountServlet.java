package com.ducky.booking.controller;

import com.ducky.booking.exception.BusinessException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/api/account")
public final class AccountServlet extends BaseServlet {
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
    HttpSession session = req.getSession(false);
    Object id = session == null ? null : session.getAttribute(USER_ID);
    Object user = null;
    if (id != null) {
      try {
        user = app().users().get(id.toString());
      } catch (BusinessException exception) {
        if (exception.getStatus() != 404) throw exception;
        session.invalidate();
      }
    }
    json(req, res, user);
  }
}
