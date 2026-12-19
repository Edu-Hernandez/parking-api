package com.edu.parking_api.auth.application;

import com.edu.parking_api.auth.application.dto.AuthTokens;
import com.edu.parking_api.auth.domain.exception.InvalidRefreshTokenException;
import com.edu.parking_api.auth.domain.model.RefreshToken;
import com.edu.parking_api.auth.domain.model.RefreshTokenRevokeReason;
import com.edu.parking_api.auth.domain.port.TokenProvider;
import com.edu.parking_api.support.Fixtures;
import com.edu.parking_api.support.InMemoryRefreshTokenRepository;
import com.edu.parking_api.users.domain.model.User;
import com.edu.parking_api.users.domain.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RefreshUseCaseTest {

    private final UUID userId = UUID.randomUUID();

    private InMemoryRefreshTokenRepository refreshRepository;
    private UserRepository userRepository;
    private TokenProvider tokenProvider;
    private RefreshTokenService refreshTokenService;
    private RefreshUseCase refreshUseCase;
    private LogoutUseCase logoutUseCase;

    @BeforeEach
    void setUp() {
        refreshRepository = new InMemoryRefreshTokenRepository();
        userRepository = mock(UserRepository.class);
        tokenProvider = mock(TokenProvider.class);
        when(tokenProvider.issue(any(), any(), anyInt())).thenReturn("access-token");

        refreshTokenService = new RefreshTokenService(refreshRepository, 14);
        refreshUseCase = new RefreshUseCase(refreshTokenService, userRepository, tokenProvider);
        logoutUseCase = new LogoutUseCase(refreshTokenService);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user(true)));
    }

    @Test
    void rotatesRefreshTokenAndIssuesNewAccessToken() {
        String original = refreshTokenService.issue(userId);

        AuthTokens tokens = refreshUseCase.execute(original);

        assertEquals("access-token", tokens.accessToken());
        assertNotEquals(original, tokens.refreshToken());
        assertTrue(refreshTokenService.find(original).orElseThrow().isRevoked());
        assertFalse(refreshTokenService.find(tokens.refreshToken()).orElseThrow().isRevoked());
    }

    @Test
    void rotatedTokenIsRevokedWithTheRotatedReason() {
        String original = refreshTokenService.issue(userId);

        refreshUseCase.execute(original);

        assertEquals(RefreshTokenRevokeReason.ROTATED,
                refreshTokenService.find(original).orElseThrow().getRevokeReason());
    }

    @Test
    void accessTokenCarriesTheCurrentTokenVersion() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(user(true)));
        String original = refreshTokenService.issue(userId);

        refreshUseCase.execute(original);

        verify(tokenProvider).issue(userId, Fixtures.USER_EMAIL, 0);
    }

    @Test
    void reusingRotatedTokenRevokesAllSessionsOfTheUser() {
        String otherSession = refreshTokenService.issue(userId);
        String original = refreshTokenService.issue(userId);
        AuthTokens rotated = refreshUseCase.execute(original);

        // Reusar el token ya rotado debe fallar y cerrar todas las sesiones.
        assertThrows(InvalidRefreshTokenException.class, () -> refreshUseCase.execute(original));

        assertTrue(refreshTokenService.find(otherSession).orElseThrow().isRevoked());
        assertTrue(refreshTokenService.find(rotated.refreshToken()).orElseThrow().isRevoked());
        assertThrows(InvalidRefreshTokenException.class,
                () -> refreshUseCase.execute(rotated.refreshToken()));
    }

    @Test
    void reusingTokenRevokedByPasswordChangeDoesNotCloseTheCurrentSession() {
        String otherDevice = refreshTokenService.issue(userId);
        refreshTokenService.revokeAllActive(userId, RefreshTokenRevokeReason.PASSWORD_CHANGED);
        String currentDevice = refreshTokenService.issue(userId);

        // El dispositivo desalojado recibe 401 pero no debe revocar la sesión nueva.
        assertThrows(InvalidRefreshTokenException.class, () -> refreshUseCase.execute(otherDevice));

        assertFalse(refreshTokenService.find(currentDevice).orElseThrow().isRevoked());
        assertNotNull(refreshUseCase.execute(currentDevice));
    }

    @Test
    void reusingTokenRevokedByLogoutDoesNotCloseOtherSessions() {
        String loggedOut = refreshTokenService.issue(userId);
        String otherSession = refreshTokenService.issue(userId);
        logoutUseCase.execute(loggedOut);

        assertThrows(InvalidRefreshTokenException.class, () -> refreshUseCase.execute(loggedOut));

        assertFalse(refreshTokenService.find(otherSession).orElseThrow().isRevoked());
    }

    @Test
    void reuseOfLegacyTokenWithoutReasonIsTreatedAsSuspicious() {
        String raw = "legacy-token-value";
        RefreshToken legacy = RefreshToken.reconstitute(
                UUID.randomUUID(),
                userId,
                RefreshTokenService.hash(raw),
                Instant.now().plus(Duration.ofDays(1)),
                Instant.now(),
                Instant.now(),
                null);
        refreshRepository.save(legacy);
        String otherSession = refreshTokenService.issue(userId);

        assertThrows(InvalidRefreshTokenException.class, () -> refreshUseCase.execute(raw));

        assertTrue(refreshTokenService.find(otherSession).orElseThrow().isRevoked());
    }

    @Test
    void rejectsExpiredRefreshToken() {
        String raw = "expired-token-value";
        refreshRepository.save(RefreshToken.issue(
                userId,
                RefreshTokenService.hash(raw),
                Duration.ofDays(-1),
                Instant.now()));

        assertThrows(InvalidRefreshTokenException.class, () -> refreshUseCase.execute(raw));
    }

    @Test
    void rejectsUnknownRefreshToken() {
        assertThrows(InvalidRefreshTokenException.class,
                () -> refreshUseCase.execute("no-existe"));
    }

    @Test
    void rejectsRefreshForDeactivatedUser() {
        String raw = refreshTokenService.issue(userId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user(false)));

        assertThrows(InvalidRefreshTokenException.class, () -> refreshUseCase.execute(raw));
    }

    @Test
    void logoutRevokesTokenSoItCannotBeRefreshed() {
        String raw = refreshTokenService.issue(userId);

        logoutUseCase.execute(raw);

        assertThrows(InvalidRefreshTokenException.class, () -> refreshUseCase.execute(raw));
    }

    @Test
    void logoutIsIdempotentAndAcceptsUnknownToken() {
        String raw = refreshTokenService.issue(userId);
        logoutUseCase.execute(raw);

        assertDoesNotThrow(() -> logoutUseCase.execute(raw));
        assertDoesNotThrow(() -> logoutUseCase.execute("no-existe"));
    }

    private User user(boolean active) {
        return Fixtures.user(userId, active, false);
    }
}
