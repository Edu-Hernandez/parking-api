package com.edu.parking_api.auth.application;

import com.edu.parking_api.auth.application.dto.AuthTokens;
import com.edu.parking_api.auth.application.dto.ChangePasswordCommand;
import com.edu.parking_api.auth.domain.model.RefreshTokenRevokeReason;
import com.edu.parking_api.auth.domain.port.CredentialVerifier;
import com.edu.parking_api.auth.domain.port.TokenProvider;
import com.edu.parking_api.exception.InvalidInputException;
import com.edu.parking_api.users.domain.exception.UserNotFoundException;
import com.edu.parking_api.users.domain.model.User;
import com.edu.parking_api.users.domain.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChangePasswordUseCase {

    private final UserRepository userRepository;
    private final CredentialVerifier credentialVerifier;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenService refreshTokenService;
    private final TokenProvider tokenProvider;

    public ChangePasswordUseCase(
            UserRepository userRepository,
            CredentialVerifier credentialVerifier,
            PasswordEncoder passwordEncoder,
            RefreshTokenService refreshTokenService,
            TokenProvider tokenProvider) {
        this.userRepository = userRepository;
        this.credentialVerifier = credentialVerifier;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenService = refreshTokenService;
        this.tokenProvider = tokenProvider;
    }

    @Transactional
    public AuthTokens execute(ChangePasswordCommand command) {
        User user = userRepository.findById(command.userId())
                .orElseThrow(UserNotFoundException::new);

        if (!credentialVerifier.matches(command.currentPassword(), user.getPasswordHash())) {
            throw new InvalidInputException("La contraseña actual es incorrecta");
        }

        if (credentialVerifier.matches(command.newPassword(), user.getPasswordHash())) {
            throw new InvalidInputException("La nueva contraseña debe ser diferente a la actual");
        }

        user.changePassword(passwordEncoder.encode(command.newPassword()));
        user.invalidateSessions();
        userRepository.save(user);

        // Revoca los refresh tokens de otros dispositivos y emite un nuevo par de tokens para esta sesión.
        refreshTokenService.revokeAllActive(user.getId(), RefreshTokenRevokeReason.PASSWORD_CHANGED);
        String accessToken = tokenProvider.issue(user.getId(), user.getEmail(), user.getTokenVersion());
        String refreshToken = refreshTokenService.issue(user.getId());
        return new AuthTokens(accessToken, refreshToken);
    }
}
