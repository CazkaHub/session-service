package com.cazka.session.lockerstate.application;

import com.cazka.session.lockerstate.domain.DoorState;
import com.cazka.session.lockerstate.domain.LockState;
import com.cazka.session.lockerstate.domain.OccupancyStatus;
import com.cazka.session.lockerstate.domain.RelayState;
import com.cazka.session.lockerstate.infrastructure.LockerOperationalStateJpaEntity;
import com.cazka.session.lockerstate.infrastructure.SpringDataLockerOperationalStateRepository;
import com.cazka.session.session.domain.SessionStatus;
import com.cazka.session.session.infrastructure.ChargingSessionJpaEntity;
import com.cazka.session.session.infrastructure.SpringDataChargingSessionRepository;
import com.cazka.session.tapevent.domain.TapType;
import com.cazka.session.tapevent.infrastructure.SpringDataTapEventRepository;
import com.cazka.session.tapevent.infrastructure.TapEventJpaEntity;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LockerStateAndTapEventService {

    private final SpringDataLockerOperationalStateRepository lockerStateRepository;
    private final SpringDataChargingSessionRepository sessionRepository;
    private final SpringDataTapEventRepository tapEventRepository;
    private final Clock clock;

    public LockerStateAndTapEventService(
            SpringDataLockerOperationalStateRepository lockerStateRepository,
            SpringDataChargingSessionRepository sessionRepository,
            SpringDataTapEventRepository tapEventRepository,
            Clock clock) {
        this.lockerStateRepository = lockerStateRepository;
        this.sessionRepository = sessionRepository;
        this.tapEventRepository = tapEventRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<LockerOperationalStateJpaEntity> listByStation(UUID stationId) {
        return lockerStateRepository.findByStationIdOrderByLockerIdAsc(stationId);
    }

    @Transactional
    public LockerOperationalStateJpaEntity recordHardwareState(
            UUID lockerId,
            UUID stationId,
            UUID deviceId,
            DoorState doorState,
            LockState lockState,
            RelayState relayState,
            BigDecimal initialMeterWh,
            Instant occurredAt) {
        Instant eventTime = occurredAt != null ? occurredAt : clock.instant();
        Instant now = clock.instant();

        Optional<ChargingSessionJpaEntity> activeSessionOpt =
                sessionRepository.findByLockerIdAndStatusForUpdate(lockerId, SessionStatus.ACTIVE);

        if (activeSessionOpt.isPresent()) {
            ChargingSessionJpaEntity session = activeSessionOpt.get();
            boolean changed = false;
            if (doorState == DoorState.CLOSED && session.getRentalStartedAt() == null) {
                session.setRentalStartedAt(eventTime);
                changed = true;
            }
            if (relayState == RelayState.ON
                    && initialMeterWh != null
                    && initialMeterWh.compareTo(BigDecimal.ZERO) >= 0
                    && session.getEnergyStartedAt() == null) {
                session.setEnergyStartedAt(eventTime);
                session.setInitialMeterWh(initialMeterWh);
                changed = true;
            }
            if (changed) {
                session.setUpdatedAt(now);
                sessionRepository.saveAndFlush(session);
            }
        }

        LockerOperationalStateJpaEntity state =
                lockerStateRepository
                        .findByLockerIdForUpdate(lockerId)
                        .orElseGet(() ->
                                new LockerOperationalStateJpaEntity(
                                        lockerId,
                                        stationId,
                                        deviceId,
                                        activeSessionOpt.isPresent()
                                                ? OccupancyStatus.OCCUPIED
                                                : OccupancyStatus.AVAILABLE,
                                        doorState,
                                        lockState,
                                        relayState,
                                        activeSessionOpt
                                                .map(ChargingSessionJpaEntity::getId)
                                                .orElse(null),
                                        now));

        state.setStationId(stationId);
        state.setActiveDeviceId(deviceId);
        state.setDoorState(doorState);
        state.setLockState(lockState);
        state.setRelayState(relayState);
        if (activeSessionOpt.isPresent()) {
            state.setOccupancyStatus(OccupancyStatus.OCCUPIED);
            state.setCurrentSessionId(activeSessionOpt.get().getId());
        } else if (doorState == DoorState.CLOSED
                && lockState == LockState.LOCKED
                && relayState == RelayState.OFF) {
            state.setOccupancyStatus(OccupancyStatus.AVAILABLE);
            state.setCurrentSessionId(null);
        }
        state.setUpdatedAt(now);
        return lockerStateRepository.saveAndFlush(state);
    }

    @Transactional
    public TapEventJpaEntity recordTapEvent(
            UUID deviceId,
            UUID lockerId,
            UUID stationId,
            String cardUidHash,
            UUID cardId,
            TapType tapType,
            String result,
            String message,
            String idempotencyKey) {
        Optional<TapEventJpaEntity> existing =
                tapEventRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return existing.get();
        }
        return tapEventRepository.saveAndFlush(
                new TapEventJpaEntity(
                        UUID.randomUUID(),
                        deviceId,
                        lockerId,
                        stationId,
                        cardUidHash.trim().toLowerCase(),
                        cardId,
                        tapType,
                        result,
                        message,
                        idempotencyKey,
                        clock.instant()));
    }
}
