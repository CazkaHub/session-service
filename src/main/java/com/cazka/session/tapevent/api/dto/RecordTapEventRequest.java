package com.cazka.session.tapevent.api.dto;

import com.cazka.session.tapevent.domain.TapType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public class RecordTapEventRequest {

    @NotNull(message = "deviceId wajib diisi")
    private UUID deviceId;

    private UUID lockerId;
    private UUID stationId;

    @NotBlank(message = "cardUidHash wajib diisi")
    @Size(min = 64, max = 64, message = "cardUidHash harus 64 karakter hex")
    private String cardUidHash;

    private UUID cardId;

    @NotNull(message = "tapType wajib diisi")
    private TapType tapType;

    @NotBlank(message = "result wajib diisi")
    @Size(max = 40)
    private String result;

    @Size(max = 255)
    private String message;

    @NotBlank(message = "idempotencyKey wajib diisi")
    @Size(max = 100)
    private String idempotencyKey;

    public RecordTapEventRequest() {}

    public UUID getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(UUID deviceId) {
        this.deviceId = deviceId;
    }

    public UUID getLockerId() {
        return lockerId;
    }

    public void setLockerId(UUID lockerId) {
        this.lockerId = lockerId;
    }

    public UUID getStationId() {
        return stationId;
    }

    public void setStationId(UUID stationId) {
        this.stationId = stationId;
    }

    public String getCardUidHash() {
        return cardUidHash;
    }

    public void setCardUidHash(String cardUidHash) {
        this.cardUidHash = cardUidHash;
    }

    public UUID getCardId() {
        return cardId;
    }

    public void setCardId(UUID cardId) {
        this.cardId = cardId;
    }

    public TapType getTapType() {
        return tapType;
    }

    public void setTapType(TapType tapType) {
        this.tapType = tapType;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public void setIdempotencyKey(String idempotencyKey) {
        this.idempotencyKey = idempotencyKey;
    }
}
