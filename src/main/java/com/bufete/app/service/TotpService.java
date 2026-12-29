package com.bufete.app.service;

import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

/** Codigos TOTP (RFC 6238): compatibles con Google Authenticator, Microsoft Authenticator, Authy, etc. */
@Service
public class TotpService {

    private static final String ALFABETO = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final int PERIODO_SEGUNDOS = 30;

    private final SecureRandom random = new SecureRandom();

    /** Secreto nuevo en Base32 (20 bytes = 32 caracteres). */
    public String generarSecreto() {
        byte[] bytes = new byte[20];
        random.nextBytes(bytes);
        return codificar(bytes);
    }

    /** Acepta el codigo actual y el anterior/siguiente (tolera relojes desfasados ~30 s). */
    public boolean verificar(String secreto, String codigo) {
        if (secreto == null || codigo == null) {
            return false;
        }
        String limpio = codigo.replaceAll("\\s", "");
        if (!limpio.matches("\\d{6}")) {
            return false;
        }
        byte[] clave = decodificar(secreto);
        long paso = System.currentTimeMillis() / 1000L / PERIODO_SEGUNDOS;
        boolean ok = false;
        for (int d = -1; d <= 1; d++) {
            String esperado = generar(clave, paso + d);
            // Se revisan los tres para que el tiempo de respuesta no dependa del acierto
            ok |= MessageDigest.isEqual(esperado.getBytes(StandardCharsets.UTF_8),
                    limpio.getBytes(StandardCharsets.UTF_8));
        }
        return ok;
    }

    /** URL "otpauth://" que se convierte en codigo QR para la app autenticadora. */
    public String urlOtpAuth(String emisor, String usuario, String secreto) {
        String etiqueta = codificarUrl(emisor) + ":" + codificarUrl(usuario);
        return "otpauth://totp/" + etiqueta
                + "?secret=" + secreto
                + "&issuer=" + codificarUrl(emisor)
                + "&algorithm=SHA1&digits=6&period=" + PERIODO_SEGUNDOS;
    }

    private String generar(byte[] clave, long contador) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(clave, "HmacSHA1"));
            byte[] h = mac.doFinal(ByteBuffer.allocate(8).putLong(contador).array());
            int offset = h[h.length - 1] & 0x0F;
            int binario = ((h[offset] & 0x7F) << 24)
                    | ((h[offset + 1] & 0xFF) << 16)
                    | ((h[offset + 2] & 0xFF) << 8)
                    | (h[offset + 3] & 0xFF);
            return String.format("%06d", binario % 1_000_000);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("No se pudo calcular el código TOTP", e);
        }
    }

    private String codificar(byte[] datos) {
        StringBuilder sb = new StringBuilder();
        int buffer = 0;
        int bits = 0;
        for (byte b : datos) {
            buffer = (buffer << 8) | (b & 0xFF);
            bits += 8;
            while (bits >= 5) {
                sb.append(ALFABETO.charAt((buffer >> (bits - 5)) & 31));
                bits -= 5;
            }
        }
        if (bits > 0) {
            sb.append(ALFABETO.charAt((buffer << (5 - bits)) & 31));
        }
        return sb.toString();
    }

    private byte[] decodificar(String texto) {
        String limpio = texto.replace("=", "").replace(" ", "").toUpperCase();
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        int buffer = 0;
        int bits = 0;
        for (char c : limpio.toCharArray()) {
            int valor = ALFABETO.indexOf(c);
            if (valor < 0) {
                continue;
            }
            buffer = (buffer << 5) | valor;
            bits += 5;
            if (bits >= 8) {
                out.write((buffer >> (bits - 8)) & 0xFF);
                bits -= 8;
            }
        }
        return out.toByteArray();
    }

    private String codificarUrl(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8).replace("+", "%20");
    }
}
