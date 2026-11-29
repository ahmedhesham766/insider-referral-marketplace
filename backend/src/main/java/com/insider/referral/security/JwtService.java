package com.insider.referral.security;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.insider.referral.user.Role;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {
    private final SecretKey key;
    private final Duration accessTtl;
    private final Clock clock;

    public JwtService(@Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.access-ttl:PT15M}") Duration accessTtl,
                      Clock clock) {
        if (secret.length() < 32) throw new IllegalStateException("app.jwt.secret must be at least 32 chars");
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.accessTtl = accessTtl;
        this.clock = clock;
    }

    public String issueAccessToken(Long userId, Role role) {
        Instant now = Instant.now(clock);
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .claim("role", role.name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(accessTtl)))
                .signWith(key)
                .compact();
    }

    public long accessTtlSeconds() { return accessTtl.toSeconds(); }

    /** @throws io.jsonwebtoken.JwtException when invalid or expired */
    public AuthPrincipal parse(String token) {
        Claims c = Jwts.parser().verifyWith(key).clock(() -> Date.from(Instant.now(clock))).build()
                .parseSignedClaims(token).getPayload();
        return new AuthPrincipal(Long.valueOf(c.getSubject()), Role.valueOf(c.get("role", String.class)));
    }
}
