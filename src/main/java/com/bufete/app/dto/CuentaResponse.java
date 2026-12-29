package com.bufete.app.dto;

public record CuentaResponse(String username, String role, String email, boolean mfaActivo) {
}
