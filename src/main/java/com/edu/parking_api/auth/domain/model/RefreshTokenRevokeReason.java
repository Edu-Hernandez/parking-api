package com.edu.parking_api.auth.domain.model;

// Motivo por el que se revoca un refresh token.
public enum RefreshTokenRevokeReason {
    ROTATED,
    PASSWORD_CHANGED,
    LOGOUT,
    REUSE_DETECTED
}
