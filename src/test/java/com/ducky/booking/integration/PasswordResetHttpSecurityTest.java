package com.ducky.booking.integration;

import static org.junit.jupiter.api.Assertions.*;
import com.ducky.booking.config.*;
import com.ducky.booking.controller.*;
import com.ducky.booking.dao.JdbcTransactionManager;
import com.ducky.booking.exception.BusinessException;
import com.ducky.booking.filter.*;
import com.ducky.booking.service.PasswordResetService;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.atomic.*;
import org.junit.jupiter.api.Test;

/** Exercise the actual servlet and security filters using small Servlet API test doubles. */
class PasswordResetHttpSecurityTest extends DatabaseFixture {
  private static <T> T proxy(Class<T> type, InvocationHandler handler) {
    return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
  }

  private static Object defaultValue(Class<?> type) {
    if (type == boolean.class) return false;
    if (type == int.class) return 0;
    if (type == long.class) return 0L;
    return null;
  }

  private class Exchange {
    final Map<String, Object> attributes = new HashMap<>();
    final Map<String, String> headers = new HashMap<>();
    final ByteArrayOutputStream output = new ByteArrayOutputStream();
    boolean invalidated;
    int status = 200;
    String path, payload = "{}", method = "POST", csrf;
    final ServletContext context = proxy(ServletContext.class, (p, m, args) ->
        m.getName().equals("getAttribute") && BaseServlet.APP_ATTRIBUTE.equals(args[0]) ? app : defaultValue(m.getReturnType()));
    final HttpSession session = proxy(HttpSession.class, (p, m, args) -> switch (m.getName()) {
      case "getAttribute" -> attributes.get(args[0]);
      case "setAttribute" -> attributes.put((String) args[0], args[1]);
      case "removeAttribute" -> attributes.remove(args[0]);
      case "invalidate" -> { invalidated = true; attributes.clear(); yield null; }
      default -> defaultValue(m.getReturnType());
    });
    final HttpServletRequest request = proxy(HttpServletRequest.class, (p, m, args) -> switch (m.getName()) {
      case "getSession" -> session;
      case "getServletContext" -> context;
      case "getServletPath" -> path;
      case "getContextPath" -> "";
      case "getMethod" -> method;
      case "getContentType" -> "application/json";
      case "getHeader" -> "X-CSRF-Token".equals(args[0]) ? csrf : null;
      case "getRemoteAddr" -> "127.0.0.1";
      case "changeSessionId" -> "rotated";
      case "getInputStream" -> new ServletInputStream() {
        final ByteArrayInputStream input = new ByteArrayInputStream(payload.getBytes(StandardCharsets.UTF_8));
        public int read() { return input.read(); }
        public boolean isFinished() { return input.available() == 0; }
        public boolean isReady() { return true; }
        public void setReadListener(ReadListener listener) {}
      };
      default -> defaultValue(m.getReturnType());
    });
    final HttpServletResponse response = proxy(HttpServletResponse.class, (p, m, args) -> switch (m.getName()) {
      case "setStatus" -> { status = (int) args[0]; yield null; }
      case "setHeader" -> headers.put((String) args[0], (String) args[1]);
      case "getOutputStream" -> new ServletOutputStream() {
        public void write(int b) { output.write(b); }
        public boolean isReady() { return true; }
        public void setWriteListener(WriteListener listener) {}
      };
      default -> defaultValue(m.getReturnType());
    });

    Exchange(String path) { this.path = path; }

    void post(PasswordResetServlet servlet, String path, Map<String, Object> data) throws Exception {
      this.path = path;
      payload = BaseServlet.JSON.writeValueAsString(data);
      output.reset();
      csrf = BaseServlet.csrf(request);
      new AuthenticationFilter().doFilter(request, response, (a, b) ->
          new CsrfFilter().doFilter(a, b, (r, s) -> servlet.service(r, s)));
    }
  }

  private PasswordResetServlet servlet(Exchange exchange) throws Exception {
    PasswordResetServlet servlet = new PasswordResetServlet();
    servlet.init(proxy(ServletConfig.class, (p, m, args) -> m.getName().equals("getServletContext")
        ? exchange.context : defaultValue(m.getReturnType())));
    return servlet;
  }

  @Test
  void servletRequiresCsrfAndServerGrantNeverBrowserVerifiedFlag() throws Exception {
    Exchange exchange = new Exchange("/api/auth/reset-password");
    var servlet = servlet(exchange);
    AtomicBoolean reached = new AtomicBoolean();
    assertThrows(BusinessException.class, () -> new CsrfFilter().doFilter(exchange.request, exchange.response,
        (a, b) -> reached.set(true)));
    assertFalse(reached.get());
    exchange.attributes.put("passwordResetChallenge", "forged");
    assertThrows(BusinessException.class, () -> exchange.post(servlet, "/api/auth/reset-password",
        Map.of("password", "NewPassword123!", "confirmPassword", "NewPassword123!", "verified", true)));
    assertNotNull(app.auth().login("test-alice@student.vgu.edu.vn", "TestingPassword123!"));
  }

  @Test
  void verificationGrantStaysInSessionAndResponseContainsNoSecrets() throws Exception {
    AtomicReference<String> code = new AtomicReference<>();
    PasswordResetService service = new PasswordResetService(new JdbcTransactionManager(new DatabaseConnection()),
        (email, otp) -> code.set(otp), Runnable::run);
    String challenge = service.request("test-alice@student.vgu.edu.vn", "127.0.0.1");
    Exchange exchange = new Exchange("/api/auth/reset-verify");
    exchange.attributes.put("passwordResetChallenge", challenge);
    var servlet = servlet(exchange);
    exchange.post(servlet, "/api/auth/reset-verify", Map.of("code", code.get()));
    String grant = (String) exchange.attributes.get("passwordResetGrant");
    assertNotNull(grant);
    String response = exchange.output.toString(StandardCharsets.UTF_8);
    assertFalse(response.contains(grant));
    assertFalse(response.contains(code.get()));
    assertFalse(response.contains(challenge));
    exchange.post(servlet, "/api/auth/reset-password", Map.of("password", "NewPassword123!", "confirmPassword", "NewPassword123!"));
    assertTrue(exchange.invalidated);
    assertNotNull(app.auth().login("test-alice@student.vgu.edu.vn", "NewPassword123!"));
  }

  @Test
  void filterRejectsRevokedSessionOnProtectedAndPublicAccountEndpoints() throws Exception {
    var login = app.auth().login("test-alice@student.vgu.edu.vn", "TestingPassword123!");
    sql("UPDATE users SET auth_version=auth_version+1 WHERE id='test-alice'");
    for (String path : List.of("/api/wallet", "/api/account")) {
      Exchange exchange = new Exchange(path);
      exchange.method = "GET";
      exchange.attributes.put(BaseServlet.USER_ID, alice);
      exchange.attributes.put(BaseServlet.AUTH_VERSION, login.get("authVersion"));
      AtomicBoolean reached = new AtomicBoolean();
      if (path.equals("/api/wallet")) {
        assertThrows(BusinessException.class, () -> new AuthenticationFilter().doFilter(exchange.request, exchange.response,
            (a, b) -> reached.set(true)));
        assertFalse(reached.get());
      } else {
        new AuthenticationFilter().doFilter(exchange.request, exchange.response, (a, b) -> reached.set(true));
        assertTrue(reached.get());
      }
      assertTrue(exchange.invalidated);
      assertNull(exchange.attributes.get(BaseServlet.USER_ID));
    }
  }

  @Test
  void adminAndMissingEmailHaveIdenticalPublicResponses() throws Exception {
    List<String> responses = new ArrayList<>();
    for (String email : List.of("test-admin@student.vgu.edu.vn", "absent@gmail.com")) {
      Exchange exchange = new Exchange("/api/auth/forgot-password");
      exchange.post(servlet(exchange), exchange.path, Map.of("email", email));
      var parsed = BaseServlet.JSON.readTree(exchange.output.toByteArray());
      responses.add(parsed.get("data").toString());
      assertEquals(200, exchange.status);
      assertEquals(PasswordResetService.REQUEST_MESSAGE, parsed.get("data").get("message").asText());
      assertFalse(exchange.output.toString(StandardCharsets.UTF_8).contains(email));
    }
    assertEquals(responses.get(0), responses.get(1));
    assertEquals(0, scalar("SELECT count(*) FROM password_resets"));
  }
}
