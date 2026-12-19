package com.edu.parking_api.auth.application;

import com.edu.parking_api.auth.domain.exception.InvalidAccessTokenException;
import com.edu.parking_api.support.Fixtures;
import com.edu.parking_api.users.domain.model.User;
import com.edu.parking_api.users.domain.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GetCurrentUserUseCaseTest {

    private final UUID userId = UUID.randomUUID();
    private final UserRepository userRepository = mock(UserRepository.class);
    private final GetCurrentUserUseCase useCase = new GetCurrentUserUseCase(userRepository);

    @Test
    void returnsActiveUserWhenTokenVersionMatches() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(Fixtures.user(userId, true, false)));

        assertEquals(userId, useCase.execute(userId, 0).getId());
    }

    @Test
    void rejectsTokenIssuedBeforeASessionInvalidation() {
        User user = Fixtures.user(userId, true, false);
        user.invalidateSessions(); // versión actual 1; el token trae la 0
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        assertThrows(InvalidAccessTokenException.class, () -> useCase.execute(userId, 0));
    }

    @Test
    void acceptsTokenIssuedAfterASessionInvalidation() {
        User user = Fixtures.user(userId, true, false);
        user.invalidateSessions();
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));

        assertEquals(userId, useCase.execute(userId, 1).getId());
    }

    @Test
    void rejectsDeactivatedUser() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(Fixtures.user(userId, false, false)));

        assertThrows(InvalidAccessTokenException.class, () -> useCase.execute(userId, 0));
    }

    @Test
    void rejectsUnknownUser() {
        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        assertThrows(InvalidAccessTokenException.class, () -> useCase.execute(userId, 0));
    }
}
