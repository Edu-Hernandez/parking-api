package com.edu.parking_api.auth.infrastructure.jwt;

import com.edu.parking_api.auth.domain.exception.InvalidAccessTokenException;
import com.edu.parking_api.auth.domain.model.AuthenticatedUser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private static final String SECRET = "test-secret-con-al-menos-32-bytes-123456";
    private static final String EMAIL = "ana@example.com";

    private final JwtTokenProvider provider = new JwtTokenProvider(SECRET, 15);
    private final UUID userId = UUID.randomUUID();

    @Test
    void roundTripsUserIdEmailAndTokenVersion() {
        String token = provider.issue(userId, EMAIL, 3);

        assertEquals(new AuthenticatedUser(userId, EMAIL, 3), provider.parse(token));
    }

    @Test
    void tokenWithoutVersionClaimIsTreatedAsVersionZero() {
        // Simula un access token emitido antes del versionado: no trae el claim "tv".
        String legacy = Jwts.builder()
                .subject(userId.toString())
                .claim("email", EMAIL)
                .issuedAt(new Date())
                .expiration(Date.from(Instant.now().plusSeconds(600)))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();

        assertEquals(0, provider.parse(legacy).tokenVersion());
    }

    @Test
    void rejectsTokenWhoseVersionClaimIsNotNumeric() {
        String tampered = Jwts.builder()
                .subject(userId.toString())
                .claim("email", EMAIL)
                .claim("tv", "abc")
                .issuedAt(new Date())
                .expiration(Date.from(Instant.now().plusSeconds(600)))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();

        assertThrows(InvalidAccessTokenException.class, () -> provider.parse(tampered));
    }

    @Test
    void rejectsTokenSignedWithAnotherSecret() {
        JwtTokenProvider other = new JwtTokenProvider("otro-secreto-distinto-de-al-menos-32-bytes", 15);
        String foreign = other.issue(userId, EMAIL, 0);

        assertThrows(InvalidAccessTokenException.class, () -> provider.parse(foreign));
    }
}
