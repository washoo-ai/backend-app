package com.bufete.app.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Login normal: {token}. Con verificacion en dos pasos activa: {mfaRequired: true, mfaToken}. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthResponse {
    private String token;
    private Boolean mfaRequired;
    private String mfaToken;

    public static AuthResponse conToken(String token) {
        return new AuthResponse(token, null, null);
    }

    public static AuthResponse requiereMfa(String mfaToken) {
        return new AuthResponse(null, true, mfaToken);
    }
}
