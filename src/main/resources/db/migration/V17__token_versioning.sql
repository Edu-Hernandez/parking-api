-- =====================================================
-- V17: Versionado de tokens
-- users.token_version: cada cambio de contraseña (o reinicio por un administrador)
-- suma 1 y invalida los access tokens emitidos con una versión anterior.
-- refresh_tokens.revoke_reason: motivo de la revocación. Un token revocado por
-- cambio de contraseña no cuenta como reuso (no debe cerrar la sesión actual).
-- Las filas anteriores quedan con revoke_reason NULL y se tratan como ROTATED.
-- =====================================================

ALTER TABLE users
    ADD COLUMN token_version INTEGER NOT NULL DEFAULT 0;

ALTER TABLE refresh_tokens
    ADD COLUMN revoke_reason VARCHAR(30);

ALTER TABLE refresh_tokens
    ADD CONSTRAINT refresh_tokens_revoke_reason_check
        CHECK (revoke_reason IS NULL OR revoke_reason IN ('ROTATED', 'PASSWORD_CHANGED', 'LOGOUT', 'REUSE_DETECTED'));
