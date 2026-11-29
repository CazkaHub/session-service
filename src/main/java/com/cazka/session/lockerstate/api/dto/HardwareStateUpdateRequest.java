package com.cazka.session.lockerstate.api.dto;

import com.cazka.session.lockerstate.domain.DoorState;
import com.cazka.session.lockerstate.domain.HardwareTriggerEvent;
import com.cazka.session.lockerstate.domain.LockState;
import com.cazka.session.lockerstate.domain.RelayState;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class HardwareStateUpdateRequest {

    @NotNull(message = "lockerId wajib diisi")
    private UUID lockerId;

    @NotNull(message = "stationId wajib diisi")
    private UUID stationId;

    @NotNull(message = "deviceId wajib diisi")
    private UUID deviceId;

    @NotNull(message = "doorState wajib diisi")
    private DoorState doorState;

    @NotNull(message = "lockState wajib diisi")
    private LockState lockState;

    @NotNull(message = "relayState wajib diisi")
    private RelayState relayState;

    private HardwareTriggerEvent triggerEvent;
    private BigDecimal initialMeterWh;
    private Instant occurredAt;

    public HardwareStateUpdateRequest() {}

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

    public UUID getDeviceId() {
        return deviceId;
    }

    public void setDeviceId(UUID deviceId) {
        this.deviceId = deviceId;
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

    public HardwareTriggerEvent getTriggerEvent() {
        return triggerEvent;
    }

    public void setTriggerEvent(HardwareTriggerEvent triggerEvent) {
        this.triggerEvent = triggerEvent;
    }

    public BigDecimal getInitialMeterWh() {
        return initialMeterWh;
    }

    public void setInitialMeterWh(BigDecimal initialMeterWh) {
        this.initialMeterWh = initialMeterWh;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(Instant occurredAt) {
        this.occurredAt = occurredAt;
    }
}
