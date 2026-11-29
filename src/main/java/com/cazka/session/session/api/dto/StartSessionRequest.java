package com.cazka.session.session.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public class StartSessionRequest {

    @NotNull(message = "cardId wajib diisi")
    private UUID cardId;

    @NotBlank(message = "cardUidHash wajib diisi")
    @Size(min = 64, max = 64, message = "cardUidHash harus 64 karakter hex")
    private String cardUidHash;

    @NotNull(message = "stationId wajib diisi")
    private UUID stationId;

    @NotNull(message = "lockerId wajib diisi")
    private UUID lockerId;

    @NotNull(message = "deviceId wajib diisi")
    private UUID deviceId;

    @NotNull(message = "tariffId wajib diisi")
    private UUID tariffId;

    @NotBlank(message = "idempotencyKey wajib diisi")
    @Size(max = 100, message = "idempotencyKey maksimal 100 karakter")
    private String idempotencyKey;

    public StartSessionRequest() {}

    public UUID getCardId() {
        return cardId;
    }

    public void setCardId(UUID cardId) {
        this.cardId = cardId;
    }

    public String getCardUidHash() {
        return cardUidHash;
    }

    public void setCardUidHash(String cardUidHash) {
        this.cardUidHash = cardUidHash;
    }

    public UUID getStationId() {
        return stationId;
    }

    public void setStationId(UUID stationId) {
        this.stationId = stationId;
    }

    public UUID getLockerId() {
        return lockerId;
    }

    public void setLockerId(UUID lockerId) {
        this.lockerId = lockerId;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(UUID deviceId) {
        this.deviceId = deviceId;
    }

    public UUID getTariffId() {
        return tariffId;
    }

    public void setTariffId(UUID tariffId) {
        this.tariffId = tariffId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }

    @Override
    public String toString() {
        return "StartSessionRequest{cardId="
                + cardId
                + ", cardUidHash='[REDACTED]'"
                + ", stationId="
                + stationId
                + ", lockerId="
                + lockerId
                + ", deviceId="
                + deviceId
                + ", tariffId="
                + tariffId
                + ", idempotencyKey='"
                + idempotencyKey
                + "'}";
    }
}
