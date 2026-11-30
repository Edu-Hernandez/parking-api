package com.edu.parking_api.reservations.infrastructure.persistence;

import com.edu.parking_api.reservations.domain.model.ReservationStatus;
import com.edu.parking_api.reservations.domain.repository.SpaceOccupancy;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
public class SpaceOccupancyAdapter implements SpaceOccupancy {

    private static final String OCCUPIED_SPACES_SQL = """
            SELECT DISTINCT r.parking_space_id
            FROM reservations r
            JOIN parking_spaces s ON s.id = r.parking_space_id
            WHERE s.parking_id = :parkingId
              AND r.status IN (:blockingStatuses)
              AND r.start_at < :requestedEnd
              AND r.end_at > :requestedStart
            """;

    private final EntityManager entityManager;

    public SpaceOccupancyAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Set<UUID> findOccupiedSpaceIds(UUID parkingId, Instant from, Instant to) {
        List<String> blockingStatuses = ReservationStatus.blocking().stream().map(Enum::name).toList();
        List<Object> rows = entityManager.createNativeQuery(OCCUPIED_SPACES_SQL)
                .setParameter("parkingId", parkingId)
                .setParameter("blockingStatuses", blockingStatuses)
                .setParameter("requestedStart", from)
                .setParameter("requestedEnd", to)
                .getResultList();
        return rows.stream().map(row -> (UUID) row).collect(Collectors.toSet());
    }
}
