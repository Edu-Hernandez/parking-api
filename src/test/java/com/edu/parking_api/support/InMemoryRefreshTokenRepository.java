package com.edu.parking_api.support;

import com.edu.parking_api.auth.domain.model.RefreshToken;
import com.edu.parking_api.auth.domain.repository.RefreshTokenRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Repositorio de refresh tokens en memoria para aislar la lógica de negocio de JPA. */
public class InMemoryRefreshTokenRepository implements RefreshTokenRepository {

    private final Map<UUID, RefreshToken> store = new HashMap<>();

    @Override
    public RefreshToken save(RefreshToken refreshToken) {
        store.put(refreshToken.getId(), refreshToken);
        return refreshToken;
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return store.values().stream()
                .filter(t -> t.getTokenHash().equals(tokenHash))
                .findFirst();
    }

    @Override
    public List<RefreshToken> findActiveByUserId(UUID userId) {
        return store.values().stream()
                .filter(t -> t.getUserId().equals(userId) && !t.isRevoked())
                .toList();
    }
}
