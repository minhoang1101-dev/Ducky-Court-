package com.ducky.booking.dto;

public record ApiResponse<T>(
    boolean success, T data, String code, String message, String serverNow) {}
