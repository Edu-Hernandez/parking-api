package com.edu.parking_api.reservations.infrastructure.persistence;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.parkings.infrastructure.persistence.ParkingJpaEntity;
import com.edu.parking_api.reservations.domain.exception.SpaceNotAvailableException;
import com.edu.parking_api.reservations.domain.model.Reservation;
import com.edu.parking_api.reservations.domain.repository.ReservationFilter;
import com.edu.parking_api.reservations.domain.repository.ReservationRepository;
import com.edu.parking_api.spaces.infrastructure.persistence.ParkingSpaceJpaEntity;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.sql.SQLException;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Repository
public class ReservationRepositoryAdapter implements ReservationRepository {

    // SQLSTATE de PostgreSQL para una violación de restricción de exclusión (reservations_no_overlapping_active).
    private static final String EXCLUSION_VIOLATION = "23P01";

    private static final Sort LATEST_START_FIRST = Sort.by(Sort.Order.desc("startAt"), Sort.Order.asc("id"));

    private final ReservationJpaRepository reservationJpaRepository;

    public ReservationRepositoryAdapter(ReservationJpaRepository reservationJpaRepository) {
        this.reservationJpaRepository = reservationJpaRepository;
    }

    @Override
    public Reservation save(Reservation reservation) {
        try {
            ReservationJpaEntity saved =
                    reservationJpaRepository.saveAndFlush(ReservationPersistenceMapper.toJpaEntity(reservation));
            return ReservationPersistenceMapper.toDomain(saved);
        } catch (DataIntegrityViolationException ex) {
            // La base es la garantía final contra reservas simultáneas sobre la misma plaza.
            if (isExclusionViolation(ex)) {
                throw new SpaceNotAvailableException();
            }
            throw ex;
        }
    }

    @Override
    public Optional<Reservation> findByIdAndUserId(UUID id, UUID userId) {
        return reservationJpaRepository.findByIdAndUserId(id, userId).map(ReservationPersistenceMapper::toDomain);
    }

    @Override
    public Optional<Reservation> findByIdAndCompanyId(UUID id, UUID companyId) {
        Specification<ReservationJpaEntity> spec = idIs(id).and(inCompany(companyId));
        return reservationJpaRepository.findOne(spec).map(ReservationPersistenceMapper::toDomain);
    }

    @Override
    public PageResult<Reservation> findByUserId(UUID userId, ReservationFilter filter, int page, int size) {
        return page(ownedBy(userId).and(filtered(filter)), page, size);
    }

    @Override
    public PageResult<Reservation> findByCompanyId(UUID companyId, ReservationFilter filter, int page, int size) {
        return page(inCompany(companyId).and(filtered(filter)), page, size);
    }

    private PageResult<Reservation> page(Specification<ReservationJpaEntity> spec, int page, int size) {
        Page<ReservationJpaEntity> result =
                reservationJpaRepository.findAll(spec, PageRequest.of(page, size, LATEST_START_FIRST));
        return new PageResult<>(
                result.getContent().stream().map(ReservationPersistenceMapper::toDomain).toList(),
                page,
                size,
                result.getTotalElements()
        );
    }

    private static boolean isExclusionViolation(Throwable error) {
        for (Throwable cause = error; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql && EXCLUSION_VIOLATION.equals(sql.getSQLState())) {
                return true;
            }
            if (cause.getCause() == cause) {
                break;
            }
        }
        return false;
    }

    private static Specification<ReservationJpaEntity> idIs(UUID id) {
        return (root, query, cb) -> cb.equal(root.get("id"), id);
    }

    private static Specification<ReservationJpaEntity> ownedBy(UUID userId) {
        return (root, query, cb) -> cb.equal(root.get("userId"), userId);
    }

    // La empresa de una reserva es la de su estacionamiento: reserva -> plaza -> estacionamiento.
    private static Specification<ReservationJpaEntity> inCompany(UUID companyId) {
        return (root, query, cb) -> {
            Subquery<UUID> spaces = query.subquery(UUID.class);
            Root<ParkingSpaceJpaEntity> space = spaces.from(ParkingSpaceJpaEntity.class);
            Root<ParkingJpaEntity> parking = spaces.from(ParkingJpaEntity.class);
            spaces.select(space.get("id")).where(
                    cb.equal(space.get("parkingId"), parking.get("id")),
                    cb.equal(parking.get("companyId"), companyId));
            return root.get("parkingSpaceId").in(spaces);
        };
    }

    private static Specification<ReservationJpaEntity> inParking(UUID parkingId) {
        return (root, query, cb) -> {
            Subquery<UUID> spaces = query.subquery(UUID.class);
            Root<ParkingSpaceJpaEntity> space = spaces.from(ParkingSpaceJpaEntity.class);
            spaces.select(space.get("id")).where(cb.equal(space.get("parkingId"), parkingId));
            return root.get("parkingSpaceId").in(spaces);
        };
    }

    private static Specification<ReservationJpaEntity> filtered(ReservationFilter filter) {
        Specification<ReservationJpaEntity> spec = (root, query, cb) -> cb.conjunction();
        if (filter.status() != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), filter.status().name()));
        }
        if (filter.parkingId() != null) {
            spec = spec.and(inParking(filter.parkingId()));
        }
        if (filter.from() != null) {
            Instant from = filter.from();
            spec = spec.and((root, query, cb) -> cb.greaterThan(root.<Instant>get("endAt"), from));
        }
        if (filter.to() != null) {
            Instant to = filter.to();
            spec = spec.and((root, query, cb) -> cb.lessThan(root.<Instant>get("startAt"), to));
        }
        return spec;
    }
}
