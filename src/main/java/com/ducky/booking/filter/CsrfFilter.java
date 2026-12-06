package com.ducky.booking.filter;

import com.ducky.booking.controller.BaseServlet;
import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.security.CsrfTokenManager;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Set;

public final class CsrfFilter implements Filter {
  private static final Set<String> SAFE = Set.of("GET", "HEAD", "OPTIONS");

  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    HttpServletRequest req = (HttpServletRequest) request;
    HttpServletResponse res = (HttpServletResponse) response;
    if (req.getServletPath().startsWith("/assets/")) {
      chain.doFilter(req, res);
      return;
    }
    String expected = BaseServlet.csrf(req);
    res.setHeader("X-CSRF-Token", expected);
    if (!SAFE.contains(req.getMethod())) {
      String actual = req.getHeader("X-CSRF-Token");
      if (!CsrfTokenManager.matches(expected, actual))
        throw new BusinessException(
            "CSRF_INVALID", "Phiên thao tác đã thay đổi. Vui lòng tải lại trang.", 403);
    }
    chain.doFilter(req, res);
  }
}
