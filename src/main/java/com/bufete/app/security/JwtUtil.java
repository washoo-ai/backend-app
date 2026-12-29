package com.bufete.app.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

@Component
public class JwtUtil {

    private final Key key;
    private final long expirationMs;

    public JwtUtil(@Value("${jwt.secret}") String secret,
                   @Value("${jwt.expiration-ms}") long expirationMs) {
        // El secreto viene en Base64 (minimo 32 bytes). Generar: openssl rand -base64 48
        this.key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        this.expirationMs = expirationMs;
    }

    public String generateToken(String username, String role) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .setSubject(username)
                .claim("role", role)
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + expirationMs))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    /** Token de un solo uso corto (5 min) que solo sirve para completar el segundo paso (codigo de 6 digitos). */
    public String generateMfaToken(String username) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .setSubject(username)
                .claim("mfa", true)
                .setIssuedAt(new Date(now))
                .setExpiration(new Date(now + 5 * 60 * 1000L))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    public boolean esTokenMfa(String token) {
        return Boolean.TRUE.equals(getClaims(token).get("mfa", Boolean.class));
    }

    public String extractUsername(String token) {
        return getClaims(token).getSubject();
    }

    // parseClaimsJws ya lanza ExpiredJwtException si el token vencio
    public boolean validateToken(String token, UserDetails userDetails) {
        return extractUsername(token).equals(userDetails.getUsername());
    }

    private Claims getClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}
