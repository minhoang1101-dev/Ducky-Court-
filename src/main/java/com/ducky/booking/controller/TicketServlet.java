package com.ducky.booking.controller;

import com.ducky.booking.integration.qr.QrCodeGenerator;
import com.ducky.booking.integration.qr.ZxingQrCodeGenerator;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Map;

@WebServlet({"/api/ticket", "/api/ticket/qr", "/api/ticket/download"})
public final class TicketServlet extends BaseServlet {
  private final QrCodeGenerator qr = new ZxingQrCodeGenerator();
  @Override
  protected void doGet(HttpServletRequest req, HttpServletResponse res)
      throws IOException, ServletException {
    Map<String, Object> ticket = app().tickets().get(uid(req), parameter(req, "id"));
    if (req.getServletPath().equals("/api/ticket")) {
      json(req, res, ticket);
      return;
    }
    res.setContentType("image/png");
    res.setHeader("Cache-Control", "private, no-store");
    if (req.getServletPath().endsWith("/download"))
      res.setHeader("Content-Disposition", "attachment; filename=\"ducky-ticket-qr.png\"");
    res.getOutputStream().write(qr.png(ticket.get("token").toString()));
  }
}
