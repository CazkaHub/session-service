package com.cazka.session.session.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;

public class CompleteSessionRequest {

    private Instant endTime;
    private BigDecimal finalMeterWh;
    private Instant finalMeterRecordedAt;
    private BigDecimal totalEnergyWh;

    @Min(value = 0, message = "durationSeconds tidak boleh negatif")
    private int durationSeconds;

    @Min(value = 0, message = "baseCostRp tidak boleh negatif")
    private long baseCostRp;

    @Min(value = 0, message = "rentalCostRp tidak boleh negatif")
    private long rentalCostRp;

    @Min(value = 0, message = "energyCostRp tidak boleh negatif")
    private long energyCostRp;

    @Min(value = 0, message = "totalCostRp tidak boleh negatif")
    private long totalCostRp;

    @Min(value = 0, message = "estimatedPlnCostRp tidak boleh negatif")
    private long estimatedPlnCostRp;

    @NotBlank(message = "idempotencyKey wajib diisi")
    @Size(max = 100, message = "idempotencyKey maksimal 100 karakter")
    private String idempotencyKey;

    private String cardUidHash;

    public CompleteSessionRequest() {}

    public Instant getEndTime() {
        return endTime;
    }

    public void setEndTime(Instant endTime) {
        this.endTime = endTime;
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

    public BigDecimal getTotalEnergyWh() {
        return totalEnergyWh;
    }

    public void setTotalEnergyWh(BigDecimal totalEnergyWh) {
        this.totalEnergyWh = totalEnergyWh;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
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

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    public String getCardUidHash() {
        return cardUidHash;
    }

    public void setCardUidHash(String cardUidHash) {
        this.cardUidHash = cardUidHash;
    }
}
