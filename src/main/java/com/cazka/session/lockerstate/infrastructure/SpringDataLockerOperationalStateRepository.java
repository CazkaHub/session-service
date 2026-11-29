package com.cazka.session.lockerstate.infrastructure;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataLockerOperationalStateRepository
        extends JpaRepository<LockerOperationalStateJpaEntity, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM LockerOperationalStateJpaEntity l WHERE l.lockerId = :lockerId")
    Optional<LockerOperationalStateJpaEntity> findByLockerIdForUpdate(
            @Param("lockerId") UUID lockerId);

    List<LockerOperationalStateJpaEntity> findByStationIdOrderByLockerIdAsc(UUID stationId);
}
