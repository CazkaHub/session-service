package com.cazka.session.session.application;

import com.cazka.session.common.error.SessionException;
import com.cazka.session.config.SessionProperties;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionLifecycleService {

    private static final Logger log = LoggerFactory.getLogger(SessionLifecycleService.class);

    private final SpringDataChargingSessionRepository sessionRepository;
    private final SpringDataLockerOperationalStateRepository lockerStateRepository;
    private final SpringDataTapEventRepository tapEventRepository;
    private final SessionProperties properties;
    private final Clock clock;

    public SessionLifecycleService(
            SpringDataChargingSessionRepository sessionRepository,
            SpringDataLockerOperationalStateRepository lockerStateRepository,
            SpringDataTapEventRepository tapEventRepository,
            SessionProperties properties,
            Clock clock) {
        this.sessionRepository = sessionRepository;
        this.lockerStateRepository = lockerStateRepository;
        this.tapEventRepository = tapEventRepository;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public SessionContextResult checkContext(String cardUidHash, UUID cardId, UUID lockerId) {
        UUID resolvedCardId = cardId;
        if (resolvedCardId == null && cardUidHash != null && !cardUidHash.isBlank()) {
            resolvedCardId =
                    tapEventRepository
                            .findFirstByCardUidHashAndCardIdIsNotNullOrderByCreatedAtDesc(
                                    cardUidHash.trim().toLowerCase())
                            .map(TapEventJpaEntity::getCardId)
                            .orElse(null);
        }

        Optional<ChargingSessionJpaEntity> lockerActiveOpt =
                sessionRepository.findByLockerIdAndStatus(lockerId, SessionStatus.ACTIVE);
        if (lockerActiveOpt.isPresent()) {
            ChargingSessionJpaEntity active = lockerActiveOpt.get();
            if (resolvedCardId != null && resolvedCardId.equals(active.getCardId())) {
                return new SessionContextResult(TapType.TAP_OUT, true, null, active);
            }
            return new SessionContextResult(TapType.TAP_OUT, false, "REJECTED_NOT_OWNER", null);
        }

        if (resolvedCardId != null) {
            Optional<ChargingSessionJpaEntity> cardActiveOpt =
                    sessionRepository.findByCardIdAndStatus(resolvedCardId, SessionStatus.ACTIVE);
            if (cardActiveOpt.isPresent()) {
                return new SessionContextResult(
                        TapType.TAP_IN, false, "REJECTED_HAS_ACTIVE_SESSION", null);
            }
        }

        return new SessionContextResult(TapType.TAP_IN, true, null, null);
    }

    @Transactional
    public ChargingSessionJpaEntity startSession(
            UUID cardId,
            String cardUidHash,
            UUID stationId,
            UUID lockerId,
            UUID deviceId,
            UUID tariffId,
            String idempotencyKey) {
        Optional<TapEventJpaEntity> existingTap =
                tapEventRepository.findByIdempotencyKey(idempotencyKey);
        if (existingTap.isPresent()) {
            return sessionRepository
                    .findByLockerIdAndStatus(lockerId, SessionStatus.ACTIVE)
                    .orElseThrow(() ->
                            new SessionException(
                                    "ERR_SESSION_CONFLICT",
                                    "Idempotency key sudah digunakan sebelumnya",
                                    HttpStatus.CONFLICT));
        }

        if (sessionRepository.findByLockerIdAndStatus(lockerId, SessionStatus.ACTIVE).isPresent()) {
            throw new SessionException(
                    "ERR_SESSION_CONFLICT",
                    "Locker sudah memiliki sesi aktif",
                    HttpStatus.CONFLICT);
        }
        if (sessionRepository.findByCardIdAndStatus(cardId, SessionStatus.ACTIVE).isPresent()) {
            throw new SessionException(
                    "ERR_SESSION_CONFLICT",
                    "Kartu sudah memiliki sesi aktif di locker lain",
                    HttpStatus.CONFLICT);
        }

        Instant now = clock.instant();
        UUID sessionId = UUID.randomUUID();
        try {
            ChargingSessionJpaEntity session =
                    sessionRepository.saveAndFlush(
                            new ChargingSessionJpaEntity(
                                    sessionId,
                                    cardId,
                                    stationId,
                                    lockerId,
                                    deviceId,
                                    tariffId,
                                    SessionStatus.ACTIVE,
                                    now,
                                    now,
                                    now));

            LockerOperationalStateJpaEntity state =
                    lockerStateRepository
                            .findByLockerIdForUpdate(lockerId)
                            .orElseGet(() ->
                                    new LockerOperationalStateJpaEntity(
                                            lockerId,
                                            stationId,
                                            deviceId,
                                            OccupancyStatus.OCCUPIED,
                                            DoorState.CLOSED,
                                            LockState.UNLOCKED,
                                            RelayState.OFF,
                                            sessionId,
                                            now));
            state.setStationId(stationId);
            state.setActiveDeviceId(deviceId);
            state.setOccupancyStatus(OccupancyStatus.OCCUPIED);
            state.setCurrentSessionId(sessionId);
            state.setUpdatedAt(now);
            lockerStateRepository.saveAndFlush(state);

            tapEventRepository.saveAndFlush(
                    new TapEventJpaEntity(
                            UUID.randomUUID(),
                            deviceId,
                            lockerId,
                            stationId,
                            cardUidHash.trim().toLowerCase(),
                            cardId,
                            TapType.TAP_IN,
                            "SUCCESS",
                            "Sesi charging dimulai",
                            idempotencyKey,
                            now));

            logSafe("SESSION_CREATE", stationId, lockerId, deviceId, sessionId, "SUCCESS");
            return session;
        } catch (DataIntegrityViolationException ex) {
            throw new SessionException(
                    "ERR_SESSION_CONFLICT",
                    "Konflik sesi aktif pada kartu atau locker",
                    HttpStatus.CONFLICT);
        }
    }

    @Transactional
    public ChargingSessionJpaEntity completeSession(
            UUID sessionId,
            Instant endTime,
            BigDecimal finalMeterWh,
            Instant finalMeterRecordedAt,
            BigDecimal totalEnergyWh,
            int durationSeconds,
            long baseCostRp,
            long rentalCostRp,
            long energyCostRp,
            long totalCostRp,
            long estimatedPlnCostRp,
            String idempotencyKey,
            String cardUidHash) {
        ChargingSessionJpaEntity session =
                sessionRepository
                        .findByIdForUpdate(sessionId)
                        .orElseThrow(() ->
                                new SessionException(
                                        "ERR_SESSION_NOT_FOUND",
                                        "Sesi tidak ditemukan",
                                        HttpStatus.NOT_FOUND));

        Optional<TapEventJpaEntity> existingTap =
                tapEventRepository.findByIdempotencyKey(idempotencyKey);
        if (existingTap.isPresent() && session.getStatus() == SessionStatus.COMPLETED) {
            return session;
        }

        if (session.getStatus() == SessionStatus.COMPLETED) {
            throw new SessionException(
                    "ERR_SESSION_ALREADY_COMPLETED",
                    "Sesi sudah diselesaikan sebelumnya",
                    HttpStatus.CONFLICT);
        }
        if (session.getStatus() != SessionStatus.ACTIVE) {
            throw new SessionException(
                    "ERR_INVALID_SESSION_STATE",
                    "Sesi tidak dalam status ACTIVE",
                    HttpStatus.CONFLICT);
        }

        if (finalMeterWh != null
                && session.getInitialMeterWh() != null
                && finalMeterWh.compareTo(session.getInitialMeterWh()) < 0) {
            throw new SessionException(
                    "ERR_INVALID_ENERGY_READING",
                    "Pembacaan meter akhir lebih kecil dari meter awal",
                    HttpStatus.UNPROCESSABLE_ENTITY);
        }

        Instant now = clock.instant();
        Instant resolvedEndTime = endTime != null ? endTime : now;
        BigDecimal resolvedTotalEnergy = totalEnergyWh;
        if (resolvedTotalEnergy == null
                && finalMeterWh != null
                && session.getInitialMeterWh() != null) {
            resolvedTotalEnergy = finalMeterWh.subtract(session.getInitialMeterWh());
        }

        session.setStatus(SessionStatus.COMPLETED);
        session.setEndTime(resolvedEndTime);
        session.setFinalMeterWh(finalMeterWh);
        session.setFinalMeterRecordedAt(finalMeterRecordedAt);
        session.setTotalEnergyWh(resolvedTotalEnergy);
        session.setDurationSeconds(durationSeconds);
        session.setBaseCostRp(baseCostRp);
        session.setRentalCostRp(rentalCostRp);
        session.setEnergyCostRp(energyCostRp);
        session.setTotalCostRp(totalCostRp);
        session.setEstimatedPlnCostRp(estimatedPlnCostRp);
        session.setUpdatedAt(now);
        ChargingSessionJpaEntity saved = sessionRepository.saveAndFlush(session);

        lockerStateRepository
                .findByLockerIdForUpdate(session.getLockerId())
                .ifPresent(state -> {
                    state.setCurrentSessionId(null);
                    state.setRelayState(RelayState.OFF);
                    state.setUpdatedAt(now);
                    lockerStateRepository.saveAndFlush(state);
                });

        String resolvedHash =
                (cardUidHash != null && !cardUidHash.isBlank())
                        ? cardUidHash.trim().toLowerCase()
                        : tapEventRepository
                                .findFirstByCardIdOrderByCreatedAtDesc(session.getCardId())
                                .map(TapEventJpaEntity::getCardUidHash)
                                .orElse("0".repeat(64));

        tapEventRepository.saveAndFlush(
                new TapEventJpaEntity(
                        UUID.randomUUID(),
                        session.getDeviceId(),
                        session.getLockerId(),
                        session.getStationId(),
                        resolvedHash,
                        session.getCardId(),
                        TapType.TAP_OUT,
                        "SUCCESS",
                        "Sesi charging selesai",
                        idempotencyKey,
                        now));

        logSafe(
                "SESSION_COMPLETE",
                session.getStationId(),
                session.getLockerId(),
                session.getDeviceId(),
                sessionId,
                "SUCCESS");
        return saved;
    }

    @Transactional
    public ChargingSessionJpaEntity forceCloseSession(UUID sessionId) {
        ChargingSessionJpaEntity session =
                sessionRepository
                        .findByIdForUpdate(sessionId)
                        .orElseThrow(() ->
                                new SessionException(
                                        "ERR_SESSION_NOT_FOUND",
                                        "Sesi tidak ditemukan",
                                        HttpStatus.NOT_FOUND));

        if (session.getStatus() == SessionStatus.FORCE_CLOSED_ADMIN) {
            return session;
        }
        if (session.getStatus() != SessionStatus.ACTIVE) {
            throw new SessionException(
                    "ERR_INVALID_SESSION_STATE",
                    "Hanya sesi ACTIVE yang dapat di-force close",
                    HttpStatus.CONFLICT);
        }

        Instant now = clock.instant();
        session.setStatus(SessionStatus.FORCE_CLOSED_ADMIN);
        session.setEndTime(now);
        session.setDurationSeconds(0);
        session.setBaseCostRp(0L);
        session.setRentalCostRp(0L);
        session.setEnergyCostRp(0L);
        session.setTotalCostRp(0L);
        session.setEstimatedPlnCostRp(0L);
        session.setUpdatedAt(now);
        ChargingSessionJpaEntity saved = sessionRepository.saveAndFlush(session);

        lockerStateRepository
                .findByLockerIdForUpdate(session.getLockerId())
                .ifPresent(state -> {
                    state.setCurrentSessionId(null);
                    state.setRelayState(RelayState.OFF);
                    state.setUpdatedAt(now);
                    lockerStateRepository.saveAndFlush(state);
                });

        logSafe(
                "SESSION_FORCE_CLOSE",
                session.getStationId(),
                session.getLockerId(),
                session.getDeviceId(),
                sessionId,
                "SUCCESS");
        return saved;
    }

    @Transactional
    public int cancelTimedOutUnclosedSessions() {
        Instant now = clock.instant();
        Instant cutoff = now.minusSeconds(properties.getSession().getDoorCloseTimeoutSeconds());
        List<ChargingSessionJpaEntity> candidates =
                sessionRepository.findTimedOutUnclosedSessions(cutoff);

        int cancelled = 0;
        for (ChargingSessionJpaEntity candidate : candidates) {
            Optional<ChargingSessionJpaEntity> lockedOpt =
                    sessionRepository.findByIdForUpdate(candidate.getId());
            if (lockedOpt.isEmpty()) {
                continue;
            }
            ChargingSessionJpaEntity session = lockedOpt.get();
            if (session.getStatus() != SessionStatus.ACTIVE
                    || session.getRentalStartedAt() != null) {
                continue;
            }

            session.setStatus(SessionStatus.CANCELLED_TIMEOUT);
            session.setEndTime(now);
            session.setDurationSeconds(0);
            session.setBaseCostRp(0L);
            session.setRentalCostRp(0L);
            session.setEnergyCostRp(0L);
            session.setTotalCostRp(0L);
            session.setEstimatedPlnCostRp(0L);
            session.setUpdatedAt(now);
            sessionRepository.saveAndFlush(session);

            lockerStateRepository
                    .findByLockerIdForUpdate(session.getLockerId())
                    .ifPresent(state -> {
                        state.setCurrentSessionId(null);
                        state.setRelayState(RelayState.OFF);
                        state.setUpdatedAt(now);
                        lockerStateRepository.saveAndFlush(state);
                    });

            cancelled++;
            logSafe(
                    "SESSION_TIMEOUT",
                    session.getStationId(),
                    session.getLockerId(),
                    session.getDeviceId(),
                    session.getId(),
                    "CANCELLED_TIMEOUT");
        }
        return cancelled;
    }

    private void logSafe(
            String operation,
            UUID stationId,
            UUID lockerId,
            UUID deviceId,
            UUID sessionId,
            String outcome) {
        MDC.put("operation", operation);
        MDC.put("outcome", outcome);
        if (stationId != null) {
            MDC.put("stationId", stationId.toString());
        }
        if (lockerId != null) {
            MDC.put("lockerId", lockerId.toString());
        }
        if (deviceId != null) {
            MDC.put("deviceId", deviceId.toString());
        }
        if (sessionId != null) {
            MDC.put("sessionId", sessionId.toString());
        }
        try {
            log.info("Session lifecycle operation completed");
        } finally {
            MDC.remove("operation");
            MDC.remove("outcome");
            MDC.remove("stationId");
            MDC.remove("lockerId");
            MDC.remove("deviceId");
            MDC.remove("sessionId");
        }
    }

    public static class SessionContextResult {

        private final TapType determinedAction;
        private final boolean canProceed;
        private final String rejectionCode;
        private final ChargingSessionJpaEntity activeSession;

        public SessionContextResult(
                TapType determinedAction,
                boolean canProceed,
                String rejectionCode,
                ChargingSessionJpaEntity activeSession) {
            this.determinedAction = determinedAction;
            this.canProceed = canProceed;
            this.rejectionCode = rejectionCode;
            this.activeSession = activeSession;
        }

        public TapType getDeterminedAction() {
            return determinedAction;
        }

        public boolean isCanProceed() {
            return canProceed;
        }

        public String getRejectionCode() {
            return rejectionCode;
        }

        public ChargingSessionJpaEntity getActiveSession() {
            return activeSession;
        }
    }
}
