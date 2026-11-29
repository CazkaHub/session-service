package com.cazka.session.session.infrastructure;

import com.cazka.session.session.domain.SessionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "charging_sessions")
public class ChargingSessionJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "card_id", nullable = false, updatable = false)
    private UUID cardId;

    @Column(name = "station_id", nullable = false, updatable = false)
    private UUID stationId;

    @Column(name = "locker_id", nullable = false, updatable = false)
    private UUID lockerId;

    @Column(name = "device_id", nullable = false, updatable = false)
    private UUID deviceId;

    @Column(name = "tariff_id", nullable = false, updatable = false)
    private UUID tariffId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private SessionStatus status;

    @Column(name = "start_time", nullable = false, updatable = false)
    private Instant startTime;

    @Column(name = "rental_started_at")
    private Instant rentalStartedAt;

    @Column(name = "energy_started_at")
    private Instant energyStartedAt;

    @Column(name = "initial_meter_wh", precision = 12, scale = 2)
    private BigDecimal initialMeterWh;

    @Column(name = "final_meter_wh", precision = 12, scale = 2)
    private BigDecimal finalMeterWh;

    @Column(name = "final_meter_recorded_at")
    private Instant finalMeterRecordedAt;

    @Column(name = "end_time")
    private Instant endTime;

    @Column(name = "duration_seconds", nullable = false)
    private int durationSeconds;

    @Column(name = "total_energy_wh", precision = 12, scale = 2)
    private BigDecimal totalEnergyWh;

    @Column(name = "base_cost_rp", nullable = false)
    private long baseCostRp;

    @Column(name = "rental_cost_rp", nullable = false)
    private long rentalCostRp;

    @Column(name = "energy_cost_rp", nullable = false)
    private long energyCostRp;

    @Column(name = "total_cost_rp", nullable = false)
    private long totalCostRp;

    @Column(name = "estimated_pln_cost_rp", nullable = false)
    private long estimatedPlnCostRp;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected ChargingSessionJpaEntity() {}

    public ChargingSessionJpaEntity(
            UUID id,
            UUID cardId,
            UUID stationId,
            UUID lockerId,
            UUID deviceId,
            UUID tariffId,
            SessionStatus status,
            Instant startTime,
            Instant createdAt,
            Instant updatedAt) {
        this.id = id;
        this.cardId = cardId;
        this.stationId = stationId;
        this.lockerId = lockerId;
        this.deviceId = deviceId;
        this.tariffId = tariffId;
        this.status = status;
        this.startTime = startTime;
        this.durationSeconds = 0;
        this.baseCostRp = 0L;
        this.rentalCostRp = 0L;
        this.energyCostRp = 0L;
        this.totalCostRp = 0L;
        this.estimatedPlnCostRp = 0L;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getCardId() {
        return cardId;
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

    public SessionStatus getStatus() {
        return status;
    }

    public void setStatus(SessionStatus status) {
        this.status = status;
    }

    public Instant getStartTime() {
        return startTime;
    }

    public Instant getRentalStartedAt() {
        return rentalStartedAt;
    }

    public void setRentalStartedAt(Instant rentalStartedAt) {
        this.rentalStartedAt = rentalStartedAt;
    }

    public Instant getEnergyStartedAt() {
        return energyStartedAt;
    }

    public void setEnergyStartedAt(Instant energyStartedAt) {
        this.energyStartedAt = energyStartedAt;
    }

    public BigDecimal getInitialMeterWh() {
        return initialMeterWh;
    }

    public void setInitialMeterWh(BigDecimal initialMeterWh) {
        this.initialMeterWh = initialMeterWh;
    }

    public BigDecimal getFinalMeterWh() {
        return finalMeterWh;
    }

    public void setFinalMeterWh(BigDecimal finalMeterWh) {
        this.finalMeterWh = finalMeterWh;
    }

    public Instant getFinalMeterRecordedAt() {
        return finalMeterRecordedAt;
    }

    public void setFinalMeterRecordedAt(Instant finalMeterRecordedAt) {
        this.finalMeterRecordedAt = finalMeterRecordedAt;
    }

    public Instant getEndTime() {
        return endTime;
    }

    public void setEndTime(Instant endTime) {
        this.endTime = endTime;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public BigDecimal getTotalEnergyWh() {
        return totalEnergyWh;
    }

    public void setTotalEnergyWh(BigDecimal totalEnergyWh) {
        this.totalEnergyWh = totalEnergyWh;
    }

    public long getBaseCostRp() {
        return baseCostRp;
    }

    public void setBaseCostRp(long baseCostRp) {
        this.baseCostRp = baseCostRp;
    }

    public long getRentalCostRp() {
        return rentalCostRp;
    }

    public void setRentalCostRp(long rentalCostRp) {
        this.rentalCostRp = rentalCostRp;
    }

    public long getEnergyCostRp() {
        return energyCostRp;
    }

    public void setEnergyCostRp(long energyCostRp) {
        this.energyCostRp = energyCostRp;
    }

    public long getTotalCostRp() {
        return totalCostRp;
    }

    public void setTotalCostRp(long totalCostRp) {
        this.totalCostRp = totalCostRp;
    }

    public long getEstimatedPlnCostRp() {
        return estimatedPlnCostRp;
    }

    public void setEstimatedPlnCostRp(long estimatedPlnCostRp) {
        this.estimatedPlnCostRp = estimatedPlnCostRp;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
