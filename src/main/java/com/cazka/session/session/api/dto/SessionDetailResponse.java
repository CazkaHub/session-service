package com.cazka.session.session.api.dto;

import com.cazka.session.session.domain.SessionStatus;
import com.cazka.session.session.infrastructure.ChargingSessionJpaEntity;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class SessionDetailResponse {

    private final UUID sessionId;
    private final SessionStatus status;
    private final UUID stationId;
    private final UUID lockerId;
    private final UUID deviceId;
    private final UUID tariffId;
    private final UUID cardId;
    private final String cardUidHashMasked;
    private final Instant startTime;
    private final Instant rentalStartedAt;
    private final Instant energyStartedAt;
    private final Instant endTime;
    private final int durationSeconds;
    private final BigDecimal initialMeterWh;
    private final BigDecimal finalMeterWh;
    private final Instant finalMeterRecordedAt;
    private final BigDecimal totalEnergyWh;
    private final BillingBreakdownResponse billingBreakdown;

    public SessionDetailResponse(
            UUID sessionId,
            SessionStatus status,
            UUID stationId,
            UUID lockerId,
            UUID deviceId,
            UUID tariffId,
            UUID cardId,
            String cardUidHashMasked,
            Instant startTime,
            Instant rentalStartedAt,
            Instant energyStartedAt,
            Instant endTime,
            int durationSeconds,
            BigDecimal initialMeterWh,
            BigDecimal finalMeterWh,
            Instant finalMeterRecordedAt,
            BigDecimal totalEnergyWh,
            BillingBreakdownResponse billingBreakdown) {
        this.sessionId = sessionId;
        this.status = status;
        this.stationId = stationId;
        this.lockerId = lockerId;
        this.deviceId = deviceId;
        this.tariffId = tariffId;
        this.cardId = cardId;
        this.cardUidHashMasked = cardUidHashMasked;
        this.startTime = startTime;
        this.rentalStartedAt = rentalStartedAt;
        this.energyStartedAt = energyStartedAt;
        this.endTime = endTime;
        this.durationSeconds = durationSeconds;
        this.initialMeterWh = initialMeterWh;
        this.finalMeterWh = finalMeterWh;
        this.finalMeterRecordedAt = finalMeterRecordedAt;
        this.totalEnergyWh = totalEnergyWh;
        this.billingBreakdown = billingBreakdown;
    }

    public static SessionDetailResponse fromEntity(
            ChargingSessionJpaEntity s, String cardUidHashMasked) {
        return new SessionDetailResponse(
                s.getId(),
                s.getStatus(),
                s.getStationId(),
                s.getLockerId(),
                s.getDeviceId(),
                s.getTariffId(),
                s.getCardId(),
                cardUidHashMasked,
                s.getStartTime(),
                s.getRentalStartedAt(),
                s.getEnergyStartedAt(),
                s.getEndTime(),
                s.getDurationSeconds(),
                s.getInitialMeterWh(),
                s.getFinalMeterWh(),
                s.getFinalMeterRecordedAt(),
                s.getTotalEnergyWh(),
                new BillingBreakdownResponse(
                        s.getBaseCostRp(),
                        s.getRentalCostRp(),
                        s.getEnergyCostRp(),
                        s.getTotalCostRp(),
                        s.getEstimatedPlnCostRp()));
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public UUID getStationId() {
        return stationId;
    }

    public UUID getLockerId() {
        return lockerId;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public UUID getTariffId() {
        return tariffId;
    }

    public UUID getCardId() {
        return cardId;
    }

    public String getCardUidHashMasked() {
        return cardUidHashMasked;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getRentalStartedAt() {
        return rentalStartedAt;
    }

    public Instant getEnergyStartedAt() {
        return energyStartedAt;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public BigDecimal getInitialMeterWh() {
        return initialMeterWh;
    }

    public BigDecimal getFinalMeterWh() {
        return finalMeterWh;
    }

    public Instant getFinalMeterRecordedAt() {
        return finalMeterRecordedAt;
    }

    public BigDecimal getTotalEnergyWh() {
        return totalEnergyWh;
    }

    public BillingBreakdownResponse getBillingBreakdown() {
        return billingBreakdown;
    }
}
