package com.edu.parking_api.spaces.infrastructure.persistence;

import com.edu.parking_api.common.PageResult;
import com.edu.parking_api.spaces.domain.model.ParkingSpace;
import com.edu.parking_api.spaces.domain.model.SpaceStatus;
import com.edu.parking_api.spaces.domain.model.SpaceType;
import com.edu.parking_api.spaces.domain.repository.ParkingSpaceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Repository
public class ParkingSpaceRepositoryAdapter implements ParkingSpaceRepository {

    private static final Sort BY_CODE = Sort.by(Sort.Direction.ASC, "code");

    private final ParkingSpaceJpaRepository spaceJpaRepository;

    public ParkingSpaceRepositoryAdapter(ParkingSpaceJpaRepository spaceJpaRepository) {
        this.spaceJpaRepository = spaceJpaRepository;
    }

    @Override
    public ParkingSpace save(ParkingSpace space) {
        ParkingSpaceJpaEntity saved = spaceJpaRepository.save(ParkingSpacePersistenceMapper.toJpaEntity(space));
        return ParkingSpacePersistenceMapper.toDomain(saved);
    }

    @Override
    public List<ParkingSpace> saveAll(List<ParkingSpace> spaces) {
        List<ParkingSpaceJpaEntity> entities = spaces.stream()
                .map(ParkingSpacePersistenceMapper::toJpaEntity)
                .toList();
        return spaceJpaRepository.saveAll(entities).stream()
                .map(ParkingSpacePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<ParkingSpace> findByIdAndParkingId(UUID id, UUID parkingId) {
        return spaceJpaRepository.findByIdAndParkingId(id, parkingId)
                .map(ParkingSpacePersistenceMapper::toDomain);
    }

    @Override
    public boolean existsByParkingIdAndCode(UUID parkingId, String code) {
        return spaceJpaRepository.existsByParkingIdAndCode(parkingId, code);
    }

    @Override
    public Set<String> findExistingCodesByParkingIdAndCodeIn(UUID parkingId, Collection<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return Set.of();
        }
        return spaceJpaRepository.findCodesByParkingIdAndCodeIn(parkingId, codes);
    }

    @Override
    public boolean existsByParkingIdAndCodeAndIdNot(UUID parkingId, String code, UUID id) {
        return spaceJpaRepository.existsByParkingIdAndCodeAndIdNot(parkingId, code, id);
    }

    @Override
    public List<ParkingSpace> findAllById(Collection<UUID> ids) {
        return spaceJpaRepository.findAllById(ids).stream().map(ParkingSpacePersistenceMapper::toDomain).toList();
    }

    @Override
    public List<ParkingSpace> findAllByParkingId(UUID parkingId, SpaceStatus status, SpaceType spaceType) {
        return spaceJpaRepository.findAll(filterOf(parkingId, status, spaceType), BY_CODE).stream()
                .map(ParkingSpacePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    public PageResult<ParkingSpace> findByParkingId(
            UUID parkingId, SpaceStatus status, SpaceType spaceType, int page, int size) {
        Specification<ParkingSpaceJpaEntity> filter = filterOf(parkingId, status, spaceType);

        Pageable pageable = PageRequest.of(page, size, BY_CODE);
        Page<ParkingSpaceJpaEntity> result = spaceJpaRepository.findAll(filter, pageable);

        return new PageResult<>(
                result.getContent().stream().map(ParkingSpacePersistenceMapper::toDomain).toList(),
                page,
                size,
                result.getTotalElements()
        );
    }

    private static Specification<ParkingSpaceJpaEntity> filterOf(
            UUID parkingId, SpaceStatus status, SpaceType spaceType) {
        Specification<ParkingSpaceJpaEntity> filter =
                (root, query, cb) -> cb.equal(root.get("parkingId"), parkingId);
        if (status != null) {
            filter = filter.and((root, query, cb) -> cb.equal(root.get("status"), status.name()));
        }
        if (spaceType != null) {
            filter = filter.and((root, query, cb) -> cb.equal(root.get("spaceType"), spaceType.name()));
        }
        return filter;
    }
}
