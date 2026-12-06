package com.ducky.booking.filter;

import com.ducky.booking.controller.BaseServlet;
import com.ducky.booking.exception.BusinessException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;

public final class ErrorFilter implements Filter {
  @Override
  public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
      throws IOException, ServletException {
    HttpServletRequest req = (HttpServletRequest) request;
    HttpServletResponse res = (HttpServletResponse) response;
    try {
      chain.doFilter(request, response);
    } catch (Exception exception) {
      if (res.isCommitted()) {
        req.getServletContext()
            .log(
                "Request failed after response was committed ("
                    + exception.getClass().getSimpleName()
                    + ").");
        return;
      }
      Throwable failure = exception;
      while (failure instanceof ServletException && failure.getCause() != null)
        failure = failure.getCause();
      int status = 500;
      String code = "SERVER_ERROR", message = "Máy chủ chưa thể xử lý. Vui lòng thử lại.";
      if (failure instanceof BusinessException business) {
        status = business.getStatus();
        code = business.getCode();
        message = business.getMessage();
      } else if (failure instanceof IllegalArgumentException) {
        status = 400;
        code = "VALIDATION";
        message = "Dữ liệu gửi lên không hợp lệ.";
      } else {
        req.getServletContext()
            .log(
                "Unhandled application request failure ("
                    + failure.getClass().getSimpleName()
                    + ").");
      }
      res.resetBuffer();
      if (req.getServletPath().startsWith("/api/")) {
        BaseServlet.writeJson(req, res, status, false, null, code, message);
      } else {
        res.setStatus(status);
        req.setAttribute("errorMessage", message);
        req.getRequestDispatcher("/WEB-INF/views/errors/error.jsp").forward(req, res);
      }
    }
  }
}
