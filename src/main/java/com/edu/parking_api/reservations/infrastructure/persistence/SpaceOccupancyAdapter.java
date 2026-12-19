package com.edu.parking_api.reservations.infrastructure.persistence;

import com.edu.parking_api.reservations.domain.model.ReservationStatus;
import com.edu.parking_api.reservations.domain.repository.SpaceOccupancy;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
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

    private static final String ACTIVE_RESERVATIONS_AT_SQL = """
            SELECT r.id, r.parking_space_id, r.status, r.license_plate, r.start_at, r.end_at
            FROM reservations r
            JOIN parking_spaces s ON s.id = r.parking_space_id
            WHERE s.parking_id = :parkingId
              AND r.status IN (:blockingStatuses)
              AND r.start_at <= :at
              AND r.end_at > :at
            """;

    private final EntityManager entityManager;

    public SpaceOccupancyAdapter(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    @SuppressWarnings("unchecked")
    public Set<UUID> findOccupiedSpaceIds(UUID parkingId, Instant from, Instant to) {
        List<String> blockingStatuses = ReservationStatus.blocking().stream().map(status -> status.name()).toList();
        List<Object> rows = entityManager.createNativeQuery(OCCUPIED_SPACES_SQL)
                .setParameter("parkingId", parkingId)
                .setParameter("blockingStatuses", blockingStatuses)
                .setParameter("requestedStart", from)
                .setParameter("requestedEnd", to)
                .getResultList();
        return rows.stream().map(row -> (UUID) row).collect(Collectors.toSet());
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<ActiveReservationSummary> findActiveReservationsAt(UUID parkingId, Instant at) {
        List<String> blockingStatuses = ReservationStatus.blocking().stream().map(status -> status.name()).toList();
        List<Object[]> rows = entityManager.createNativeQuery(ACTIVE_RESERVATIONS_AT_SQL)
                .setParameter("parkingId", parkingId)
                .setParameter("blockingStatuses", blockingStatuses)
                .setParameter("at", at)
                .getResultList();
        return rows.stream()
                .map(row -> new ActiveReservationSummary(
                        (UUID) row[0],
                        (UUID) row[1],
                        ReservationStatus.valueOf((String) row[2]),
                        (String) row[3],
                        toInstant(row[4]),
                        toInstant(row[5])
                ))
                .toList();
    }

    private static Instant toInstant(Object value) {
        if (value instanceof Instant instant) {
            return instant;
        }
        if (value instanceof Timestamp ts) {
            return ts.toInstant();
        }
        return Instant.parse(value.toString());
    }
}
