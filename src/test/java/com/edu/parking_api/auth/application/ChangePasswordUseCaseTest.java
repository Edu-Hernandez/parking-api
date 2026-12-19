package com.edu.parking_api.auth.application;

import com.edu.parking_api.auth.application.dto.AuthTokens;
import com.edu.parking_api.auth.application.dto.ChangePasswordCommand;
import com.edu.parking_api.auth.domain.model.RefreshTokenRevokeReason;
import com.edu.parking_api.auth.domain.port.CredentialVerifier;
import com.edu.parking_api.auth.domain.port.TokenProvider;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.support.Fixtures;
import com.edu.parking_api.support.InMemoryRefreshTokenRepository;
import com.edu.parking_api.users.domain.exception.UserNotFoundException;
import com.edu.parking_api.users.domain.model.User;
import com.edu.parking_api.users.domain.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class ChangePasswordUseCaseTest {

    // Mismo hash que usa Fixtures.user.
    private static final String CURRENT_HASH = "hash";

    private final UUID userId = UUID.randomUUID();

    private UserRepository userRepository;
    private CredentialVerifier credentialVerifier;
    private PasswordEncoder passwordEncoder;
    private TokenProvider tokenProvider;
    private RefreshTokenService refreshTokenService;
    private InMemoryRefreshTokenRepository refreshRepository;
    private ChangePasswordUseCase useCase;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        credentialVerifier = mock(CredentialVerifier.class);
        passwordEncoder = mock(PasswordEncoder.class);
        tokenProvider = mock(TokenProvider.class);
        refreshRepository = new InMemoryRefreshTokenRepository();
        refreshTokenService = new RefreshTokenService(refreshRepository, 14);

        useCase = new ChangePasswordUseCase(
                userRepository, credentialVerifier, passwordEncoder, refreshTokenService, tokenProvider);

        when(tokenProvider.issue(any(), any(), anyInt())).thenReturn("new-access-token");
        when(userRepository.findById(userId)).thenReturn(Optional.of(user()));
        when(credentialVerifier.matches("actual-123", CURRENT_HASH)).thenReturn(true);
        when(credentialVerifier.matches("nueva-456", CURRENT_HASH)).thenReturn(false);
        when(passwordEncoder.encode("nueva-456")).thenReturn("new-hash");
    }

    @Test
    void changesThePasswordWithAHashedValue() {
        useCase.execute(new ChangePasswordCommand(userId, "actual-123", "nueva-456"));

        verify(userRepository).save(argThat(user -> "new-hash".equals(user.getPasswordHash())));
    }

    @Test
    void revokesOtherSessionsAndIssuesANewPair() {
        String otherSession = refreshTokenService.issue(userId);

        AuthTokens tokens = useCase.execute(new ChangePasswordCommand(userId, "actual-123", "nueva-456"));

        assertTrue(refreshTokenService.find(otherSession).orElseThrow().isRevoked());
        assertEquals("new-access-token", tokens.accessToken());
        assertFalse(refreshTokenService.find(tokens.refreshToken()).orElseThrow().isRevoked());
    }

    @Test
    void revokedOtherSessionsCarryThePasswordChangedReason() {
        String otherSession = refreshTokenService.issue(userId);

        useCase.execute(new ChangePasswordCommand(userId, "actual-123", "nueva-456"));

        assertEquals(RefreshTokenRevokeReason.PASSWORD_CHANGED,
                refreshTokenService.find(otherSession).orElseThrow().getRevokeReason());
    }

    @Test
    void incrementsTokenVersionAndIssuesAccessTokenWithTheNewVersion() {
        useCase.execute(new ChangePasswordCommand(userId, "actual-123", "nueva-456"));

        verify(userRepository).save(argThat(user -> user.getTokenVersion() == 1));
        verify(tokenProvider).issue(userId, Fixtures.USER_EMAIL, 1);
    }

    @Test
    void rejectsWrongCurrentPasswordWithoutTouchingAnything() {
        when(credentialVerifier.matches("mal", CURRENT_HASH)).thenReturn(false);

        assertThrows(InvalidInputException.class,
                () -> useCase.execute(new ChangePasswordCommand(userId, "mal", "nueva-456")));
        verify(userRepository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }

    @Test
    void rejectsNewPasswordEqualToTheCurrentOne() {
        when(credentialVerifier.matches("actual-123", CURRENT_HASH)).thenReturn(true);

        assertThrows(InvalidInputException.class,
                () -> useCase.execute(new ChangePasswordCommand(userId, "actual-123", "actual-123")));
        verify(userRepository, never()).save(any());
    }

    @Test
    void failsWhenUserDoesNotExist() {
        UUID missing = UUID.randomUUID();
        when(userRepository.findById(missing)).thenReturn(Optional.empty());

        assertThrows(UserNotFoundException.class,
                () -> useCase.execute(new ChangePasswordCommand(missing, "actual-123", "nueva-456")));
    }

    @Test
    void executeRunsInsideATransaction() throws NoSuchMethodException {
        assertNotNull(ChangePasswordUseCase.class
                .getMethod("execute", ChangePasswordCommand.class)
                .getAnnotation(Transactional.class));
    }

    private User user() {
        return Fixtures.user(userId, true, false);
    }
}
