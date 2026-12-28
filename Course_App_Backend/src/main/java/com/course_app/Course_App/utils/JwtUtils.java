package com.course_app.Course_App.utils;

import java.util.Date;
import com.course_app.Course_App.account.AccountPrincipal;
import java.util.Map;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;

@Component
public class JwtUtils {

    private final SecretKey signingKey;
    private final JwtParser parser;
    private final long expiration;

    public JwtUtils(@Value("${jwt.secret}") String secret, @Value("${jwt.expiration}") long expiration) {
        signingKey = io.jsonwebtoken.security.Keys.hmacShaKeyFor(secret.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        parser = Jwts.parser().verifyWith(signingKey).build();
        this.expiration = expiration;
    }

    public record Identity(String subject, long tokenVersion) {}

    public Identity verify(String token) {
        Claims claims = parser.parseSignedClaims(token).getPayload();
        if (claims.getExpiration() == null || claims.getSubject() == null || claims.getSubject().isBlank()) {
            throw new io.jsonwebtoken.JwtException("Missing required claims");
        }
        Long version = claims.get("ver", Long.class);
        return new Identity(claims.getSubject(), version == null ? 0 : version);
    }

    public String generateToken(UserDetails userDetails) {
        long version = userDetails instanceof AccountPrincipal account ? account.tokenVersion() : 0L;
        Map<String, Object> claims = Map.of("ver", version);
        return createToken(claims, userDetails.getUsername());
    }

    private String createToken(Map<String, Object> claims, String subject) {
        return Jwts
                .builder()
                .claims(claims)
                .subject(subject)
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(signingKey)
                .compact();
    }

}
