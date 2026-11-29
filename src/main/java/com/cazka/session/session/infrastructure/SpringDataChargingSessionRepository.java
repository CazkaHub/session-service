package com.cazka.session.session.infrastructure;

import com.cazka.session.session.domain.SessionStatus;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataChargingSessionRepository
        extends JpaRepository<ChargingSessionJpaEntity, UUID>,
                JpaSpecificationExecutor<ChargingSessionJpaEntity> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM ChargingSessionJpaEntity s WHERE s.id = :id")
    Optional<ChargingSessionJpaEntity> findByIdForUpdate(@Param("id") UUID id);

    Optional<ChargingSessionJpaEntity> findByCardIdAndStatus(UUID cardId, SessionStatus status);

    Optional<ChargingSessionJpaEntity> findByLockerIdAndStatus(UUID lockerId, SessionStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
            "SELECT s FROM ChargingSessionJpaEntity s "
                    + "WHERE s.lockerId = :lockerId AND s.status = :status")
    Optional<ChargingSessionJpaEntity> findByLockerIdAndStatusForUpdate(
            @Param("lockerId") UUID lockerId, @Param("status") SessionStatus status);

    @Query(
            "SELECT s FROM ChargingSessionJpaEntity s "
                    + "WHERE s.status = 'ACTIVE' AND s.rentalStartedAt IS NULL AND s.startTime <= :cutoff")
    List<ChargingSessionJpaEntity> findTimedOutUnclosedSessions(@Param("cutoff") Instant cutoff);
}
