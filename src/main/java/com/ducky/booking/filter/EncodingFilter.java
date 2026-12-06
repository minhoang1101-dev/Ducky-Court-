package com.ducky.booking.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;

public final class EncodingFilter implements Filter {
  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    request.setCharacterEncoding("UTF-8");
    response.setCharacterEncoding("UTF-8");
    HttpServletResponse http = (HttpServletResponse) response;
    http.setHeader("X-Content-Type-Options", "nosniff");
    http.setHeader("X-Frame-Options", "DENY");
    http.setHeader("Referrer-Policy", "same-origin");
    http.setHeader("Permissions-Policy", "camera=(self), microphone=(), geolocation=()");
    if (!((HttpServletRequest) request).getRequestURI().contains("/assets/"))
      http.setHeader("Cache-Control", "no-store");
    else http.setHeader("Cache-Control", "no-cache");
    chain.doFilter(request, response);
  }
}
