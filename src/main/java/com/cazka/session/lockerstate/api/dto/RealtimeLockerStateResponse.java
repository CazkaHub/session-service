package com.cazka.session.lockerstate.api.dto;

import com.cazka.session.lockerstate.domain.DoorState;
import com.cazka.session.lockerstate.domain.LockState;
import com.cazka.session.lockerstate.domain.OccupancyStatus;
import com.cazka.session.lockerstate.domain.RelayState;
import com.cazka.session.lockerstate.infrastructure.LockerOperationalStateJpaEntity;
import java.time.Instant;
import java.util.UUID;

public class RealtimeLockerStateResponse {

    private final UUID lockerId;
    private final UUID stationId;
    private final UUID activeDeviceId;
    private final OccupancyStatus occupancyStatus;
    private final DoorState doorState;
    private final LockState lockState;
    private final RelayState relayState;
    private final UUID currentSessionId;
    private final Instant updatedAt;

    public RealtimeLockerStateResponse(
            UUID lockerId,
            UUID stationId,
            UUID activeDeviceId,
            OccupancyStatus occupancyStatus,
            DoorState doorState,
            LockState lockState,
            RelayState relayState,
            UUID currentSessionId,
            Instant updatedAt) {
        this.lockerId = lockerId;
        this.stationId = stationId;
        this.activeDeviceId = activeDeviceId;
        this.occupancyStatus = occupancyStatus;
        this.doorState = doorState;
        this.lockState = lockState;
        this.relayState = relayState;
        this.currentSessionId = currentSessionId;
        this.updatedAt = updatedAt;
    }

    public static RealtimeLockerStateResponse fromEntity(LockerOperationalStateJpaEntity e) {
        return new RealtimeLockerStateResponse(
                e.getLockerId(),
                e.getStationId(),
                e.getActiveDeviceId(),
                e.getOccupancyStatus(),
                e.getDoorState(),
                e.getLockState(),
                e.getRelayState(),
                e.getCurrentSessionId(),
                e.getUpdatedAt());
    }

    public UUID getLockerId() {
        return lockerId;
    }

    public UUID getStationId() {
        return stationId;
    }

    public UUID getActiveDeviceId() {
        return activeDeviceId;
    }

    public OccupancyStatus getOccupancyStatus() {
        return occupancyStatus;
    }

    public DoorState getDoorState() {
        return doorState;
    }

    public LockState getLockState() {
        return lockState;
    }

    public RelayState getRelayState() {
        return relayState;
    }

    public UUID getCurrentSessionId() {
        return currentSessionId;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
