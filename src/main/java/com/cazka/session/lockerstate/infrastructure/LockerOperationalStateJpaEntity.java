package com.cazka.session.lockerstate.infrastructure;

import com.cazka.session.lockerstate.domain.DoorState;
import com.cazka.session.lockerstate.domain.LockState;
import com.cazka.session.lockerstate.domain.OccupancyStatus;
import com.cazka.session.lockerstate.domain.RelayState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "locker_operational_states")
public class LockerOperationalStateJpaEntity {

    @Id
    @Column(name = "locker_id", nullable = false, updatable = false)
    private UUID lockerId;

    @Column(name = "station_id", nullable = false)
    private UUID stationId;

    @Column(name = "active_device_id")
    private UUID activeDeviceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "occupancy_status", nullable = false, length = 20)
    private OccupancyStatus occupancyStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "door_state", nullable = false, length = 15)
    private DoorState doorState;

    @Enumerated(EnumType.STRING)
    @Column(name = "lock_state", nullable = false, length = 15)
    private LockState lockState;

    @Enumerated(EnumType.STRING)
    @Column(name = "relay_state", nullable = false, length = 10)
    private RelayState relayState;

    @Column(name = "current_session_id")
    private UUID currentSessionId;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LockerOperationalStateJpaEntity() {}

    public LockerOperationalStateJpaEntity(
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

    public UUID getLockerId() {
        return lockerId;
    }

    public UUID getStationId() {
        return stationId;
    }

    public void setStationId(UUID stationId) {
        this.stationId = stationId;
    }

    public UUID getActiveDeviceId() {
        return activeDeviceId;
    }

    public void setActiveDeviceId(UUID activeDeviceId) {
        this.activeDeviceId = activeDeviceId;
    }

    public OccupancyStatus getOccupancyStatus() {
        return occupancyStatus;
    }

    public void setOccupancyStatus(OccupancyStatus occupancyStatus) {
        this.occupancyStatus = occupancyStatus;
    }

    public DoorState getDoorState() {
        return doorState;
    }

    public void setDoorState(DoorState doorState) {
        this.doorState = doorState;
    }

    public LockState getLockState() {
        return lockState;
    }

    public void setLockState(LockState lockState) {
        this.lockState = lockState;
    }

    public RelayState getRelayState() {
        return relayState;
    }

    public void setRelayState(RelayState relayState) {
        this.relayState = relayState;
    }

    public UUID getCurrentSessionId() {
        return currentSessionId;
    }

    public void setCurrentSessionId(UUID currentSessionId) {
        this.currentSessionId = currentSessionId;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
