package com.edu.parking_api.auth.domain.model;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public class RefreshToken {

    private final UUID id;
    private final UUID userId;
    private final String tokenHash;
    private final Instant expiresAt;
    private final Instant createdAt;
    private Instant revokedAt;
    private RefreshTokenRevokeReason revokeReason;

    private RefreshToken(
            UUID id,
            UUID userId,
            String tokenHash,
            Instant expiresAt,
            Instant createdAt,
            Instant revokedAt,
            RefreshTokenRevokeReason revokeReason) {
        this.id = id;
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
        this.revokedAt = revokedAt;
        this.revokeReason = revokeReason;
    }

    public static RefreshToken issue(UUID userId, String tokenHash, Duration ttl, Instant now) {
        return new RefreshToken(UUID.randomUUID(), userId, tokenHash, now.plus(ttl), now, null, null);
    }

    public static RefreshToken reconstitute(
            UUID id,
            UUID userId,
            String tokenHash,
            Instant expiresAt,
            Instant createdAt,
            Instant revokedAt,
            RefreshTokenRevokeReason revokeReason) {
        return new RefreshToken(id, userId, tokenHash, expiresAt, createdAt, revokedAt, revokeReason);
    }

    /** Revoca el token una sola vez: la primera revocación conserva su motivo. */
    public void revoke(Instant now, RefreshTokenRevokeReason reason) {
        if (revokedAt == null) {
            revokedAt = now;
            revokeReason = reason;
        }
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    // Indica si un uso de este token revocado es reuso sospechoso (posible robo).
    public boolean isSuspiciousReuse() {
        return revokeReason == null || revokeReason == RefreshTokenRevokeReason.ROTATED;
    }

    public boolean isExpiredAt(Instant now) {
        return !now.isBefore(expiresAt);
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public RefreshTokenRevokeReason getRevokeReason() {
        return revokeReason;
    }
}
