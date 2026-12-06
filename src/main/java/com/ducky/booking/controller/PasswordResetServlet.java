package com.ducky.booking.controller;

import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.security.CsrfTokenManager;
import com.ducky.booking.security.SecureTokenGenerator;
import com.ducky.booking.service.PasswordResetService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet({"/auth/forgot-password", "/api/auth/forgot-password",
    "/api/auth/reset-verify", "/api/auth/reset-password"})
public final class PasswordResetServlet extends BaseServlet {
  private static final String CHALLENGE = "passwordResetChallenge";
  private static final String GRANT = "passwordResetGrant";

  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
    if (!"/auth/forgot-password".equals(req.getServletPath())) {
      methodNotAllowed(req, res);
      return;
    }
    res.setHeader("Cache-Control", "no-store");
    view(req, res, "auth/forgot-password");
  }

  @Override
  protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
    Map<String, Object> data = body(req);
    HttpSession session = req.getSession();
    synchronized (session) {
      switch (req.getServletPath()) {
        case "/api/auth/forgot-password" -> {
          // Use container-resolved remote IP, never an untrusted client X-Forwarded-For header.
          String challenge = app().passwordResets().request(text(data, "email"), req.getRemoteAddr());
          session.removeAttribute(GRANT);
          if (challenge != null) session.setAttribute(CHALLENGE, challenge);
          else if (session.getAttribute(CHALLENGE) == null)
            session.setAttribute(CHALLENGE, SecureTokenGenerator.id());
          json(req, res, Map.of("message", PasswordResetService.REQUEST_MESSAGE));
        }
        case "/api/auth/reset-verify" -> {
          String grant = app().passwordResets().verify(challenge(session), text(data, "code"));
          req.changeSessionId();
          session.setAttribute(GRANT, grant);
          CsrfTokenManager.rotate(session);
          json(req, res, Map.of("message", "Mã hợp lệ. Hãy nhập mật khẩu mới trong 5 phút."));
        }
        case "/api/auth/reset-password" -> {
          Object confirmation = data.get("confirmPassword");
          app().passwordResets().reset(challenge(session), (String) session.getAttribute(GRANT),
              password(data), confirmation instanceof String value ? value : null);
          session.invalidate();
          json(req, res, Map.of("message", PasswordResetService.SUCCESS_MESSAGE));
        }
        default -> methodNotAllowed(req, res);
      }
    }
  }

  private String challenge(HttpSession session) {
    Object value = session.getAttribute(CHALLENGE);
    if (value == null) throw new BusinessException("RESET_INVALID", "Vui lòng yêu cầu mã xác minh trước.", 400);
    return value.toString();
  }
}
