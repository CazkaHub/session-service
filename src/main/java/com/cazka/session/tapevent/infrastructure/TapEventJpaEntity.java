package com.cazka.session.tapevent.infrastructure;

import com.cazka.session.tapevent.domain.TapType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "tap_events")
public class TapEventJpaEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "device_id", nullable = false, updatable = false)
    private UUID deviceId;

    @Column(name = "locker_id")
    private UUID lockerId;

    @Column(name = "station_id")
    private UUID stationId;

    @Column(name = "card_uid_hash", nullable = false, length = 64)
    private String cardUidHash;

    @Column(name = "card_id")
    private UUID cardId;

    @Enumerated(EnumType.STRING)
    @Column(name = "tap_type", nullable = false, length = 15)
    private TapType tapType;

    @Column(name = "result", nullable = false, length = 40)
    private String result;

    @Column(name = "message")
    private String message;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 100)
    private String idempotencyKey;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TapEventJpaEntity() {}

    public TapEventJpaEntity(
            UUID id,
            UUID deviceId,
            UUID lockerId,
            UUID stationId,
            String cardUidHash,
            UUID cardId,
            TapType tapType,
            String result,
            String message,
            String idempotencyKey,
            Instant createdAt) {
        this.id = id;
        this.deviceId = deviceId;
        this.lockerId = lockerId;
        this.stationId = stationId;
        this.cardUidHash = cardUidHash;
        this.cardId = cardId;
        this.tapType = tapType;
        this.result = result;
        this.message = message;
        this.idempotencyKey = idempotencyKey;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getDeviceId() {
        return deviceId;
    }

    public UUID getLockerId() {
        return lockerId;
    }

    public UUID getStationId() {
        return stationId;
    }

    public String getCardUidHash() {
        return cardUidHash;
    }

    public UUID getCardId() {
        return cardId;
    }

    public TapType getTapType() {
        return tapType;
    }

    public String getResult() {
        return result;
    }

    public String getMessage() {
        return message;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
