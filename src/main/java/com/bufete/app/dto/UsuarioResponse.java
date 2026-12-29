package com.bufete.app.dto;

public record UsuarioResponse(Long id, String username, String role, String email, boolean mfaActivo) {
}
