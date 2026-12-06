package com.ducky.booking.filter;

import com.ducky.booking.exception.BusinessException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

public final class AdminFilter implements Filter {
  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    HttpServletRequest req = (HttpServletRequest) request;
    String path = req.getServletPath();
    if (path.equals("/admin") || path.startsWith("/admin/") || path.startsWith("/api/admin/")) {
      Object user = req.getAttribute("currentUser");
      if (!(user instanceof Map<?, ?> map) || !"ADMIN".equals(map.get("role")))
        throw new BusinessException("FORBIDDEN", "Bạn không có quyền quản trị.", 403);
    }
    chain.doFilter(request, response);
  }
}
