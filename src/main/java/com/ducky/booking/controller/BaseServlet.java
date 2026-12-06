package com.ducky.booking.controller;

import com.ducky.booking.config.AppContext;
import com.ducky.booking.dto.ApiResponse;
import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.security.CsrfTokenManager;
import com.ducky.booking.util.JsonUtil;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

public abstract class BaseServlet extends HttpServlet {
  public static final String APP_ATTRIBUTE = AppContext.class.getName();
  public static final String USER_ID = "userId";
  public static final String AUTH_VERSION = "authVersion";
  public static final String REGISTRATION_ID = "registrationId";
  public static final String CSRF = "csrfToken";
  public static final ObjectMapper JSON = JsonUtil.MAPPER;

  @Override
  protected void doGet(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    methodNotAllowed(request, response);
  }

  @Override
  protected void doPost(HttpServletRequest request, HttpServletResponse response)
      throws ServletException, IOException {
    methodNotAllowed(request, response);
  }

  protected void methodNotAllowed(HttpServletRequest request, HttpServletResponse response)
      throws IOException {
    writeJson(
        request,
        response,
        405,
        false,
        null,
        "METHOD_NOT_ALLOWED",
        "Phương thức không được hỗ trợ.");
  }

  protected AppContext app() {
    AppContext app = (AppContext) getServletContext().getAttribute(APP_ATTRIBUTE);
    if (app == null)
      throw new BusinessException("SERVICE_UNAVAILABLE", "Ứng dụng chưa khởi động xong.", 503);
    return app;
  }

  protected String uid(HttpServletRequest request) {
    HttpSession session = request.getSession(false);
    Object id = session == null ? null : session.getAttribute(USER_ID);
    if (id == null)
      throw new BusinessException("AUTH_REQUIRED", "Bạn cần đăng nhập để tiếp tục.", 401);
    return id.toString();
  }

  protected void view(HttpServletRequest request, HttpServletResponse response, String name)
      throws ServletException, IOException {
    csrf(request);
    response.setContentType("text/html;charset=UTF-8");
    request.getRequestDispatcher("/WEB-INF/views/" + name + ".jsp").forward(request, response);
  }

  protected Map<String, Object> body(HttpServletRequest request) throws IOException {
    String contentType = request.getContentType();
    if (contentType == null || !contentType.toLowerCase(Locale.ROOT).startsWith("application/json"))
      throw new BusinessException("INVALID_CONTENT_TYPE", "Yêu cầu cần dùng JSON.", 415);
    byte[] bytes = request.getInputStream().readNBytes(65537);
    if (bytes.length > 65536)
      throw new BusinessException("REQUEST_TOO_LARGE", "Dữ liệu gửi lên quá lớn.", 413);
    try {
      Map<String, Object> result =
          JSON.readValue(bytes, new TypeReference<Map<String, Object>>() {});
      if (result == null) throw new IllegalArgumentException();
      return result;
    } catch (Exception exception) {
      throw new BusinessException("INVALID_JSON", "Dữ liệu JSON không hợp lệ.", 400);
    }
  }

  protected static String text(Map<String, Object> data, String key) {
    Object value = data.get(key);
    if (!(value instanceof String str) || str.isBlank() || str.length() > 4096)
      throw new BusinessException("VALIDATION", "Thông tin " + key + " chưa hợp lệ.", 400);
    return str.trim();
  }

  protected static String password(Map<String, Object> data) {
    Object value = data.get("password");
    if (!(value instanceof String str) || str.isEmpty() || str.length() > 128)
      throw new BusinessException("VALIDATION", "Mật khẩu chưa hợp lệ.", 400);
    return str;
  }

  protected static long amount(Map<String, Object> data, String key) {
    try {
      Object value = data.get(key);
      if (value == null || value instanceof Boolean) throw new NumberFormatException();
      return new BigDecimal(value.toString()).longValueExact();
    } catch (NumberFormatException | ArithmeticException exception) {
      throw new BusinessException("VALIDATION", "Số tiền phải là số nguyên VND hợp lệ.", 400);
    }
  }

  protected static String parameter(HttpServletRequest request, String key) {
    String value = request.getParameter(key);
    if (value == null || value.isBlank() || value.length() > 200)
      throw new BusinessException("VALIDATION", "Thông tin " + key + " chưa hợp lệ.", 400);
    return value.trim();
  }

  protected void json(HttpServletRequest request, HttpServletResponse response, Object data)
      throws IOException {
    writeJson(request, response, 200, true, data, null, null);
  }

  public static void writeJson(
      HttpServletRequest request,
      HttpServletResponse response,
      int status,
      boolean success,
      Object data,
      String code,
      String message)
      throws IOException {
    response.setStatus(status);
    response.setContentType("application/json;charset=UTF-8");
    response.setHeader("Cache-Control", "no-store");
    response.setHeader("X-CSRF-Token", csrf(request));
    JSON.writeValue(
        response.getOutputStream(),
        new ApiResponse<>(success, data, code, message, Instant.now().toString()));
  }

  public static String csrf(HttpServletRequest request) {
    return CsrfTokenManager.ensure(request.getSession());
  }

  protected void signedIn(HttpServletRequest request, Map<String, Object> user) {
    request.getSession();
    request.changeSessionId();
    request.getSession().setAttribute(USER_ID, user.get("id").toString());
    request.getSession().setAttribute(AUTH_VERSION, user.remove("authVersion"));
    request.getSession().removeAttribute(REGISTRATION_ID);
    request.getSession().removeAttribute("passwordResetChallenge");
    request.getSession().removeAttribute("passwordResetGrant");
    CsrfTokenManager.rotate(request.getSession());
  }

  protected String registration(HttpServletRequest request) {
    Object id = request.getSession().getAttribute(REGISTRATION_ID);
    if (id == null)
      throw new BusinessException("REGISTRATION_REQUIRED", "Hãy đăng ký trước khi xác minh.", 400);
    return id.toString();
  }
}
