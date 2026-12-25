package com.spendy.security;

import com.spendy.config.AppProperties;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/** HS256 access tokens, 15-minute expiry (assumption A2). */
@Service
public class JwtService {
    private final SecretKey key;
    private final long ttlMinutes;

    public JwtService(AppProperties props) {
        this.key = Keys.hmacShaKeyFor(props.getJwtSecret().getBytes(StandardCharsets.UTF_8));
        this.ttlMinutes = props.getJwtTtlMinutes();
    }

    public String issue(UUID userId) {
        Instant now = Instant.now();
        return Jwts.builder()
            .subject(userId.toString())
            .issuer("spendy")
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusSeconds(ttlMinutes * 60)))
            .signWith(key)
            .compact();
    }

    /** Returns the user id, or throws JwtException for invalid/expired tokens. */
    public UUID verify(String token) {
        var claims = Jwts.parser().verifyWith(key).requireIssuer("spendy").build()
            .parseSignedClaims(token).getPayload();
        return UUID.fromString(claims.getSubject());
    }

    public boolean isExpired(String token) {
        try {
            verify(token);
            return false;
        } catch (io.jsonwebtoken.ExpiredJwtException e) {
            return true;
        } catch (JwtException e) {
            throw e;
        }
    }
}
