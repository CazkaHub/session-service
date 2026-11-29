package com.cazka.session.session.api;

import com.cazka.session.lockerstate.api.dto.HardwareStateUpdateRequest;
import com.cazka.session.lockerstate.api.dto.RealtimeLockerStateResponse;
import com.cazka.session.lockerstate.application.LockerStateAndTapEventService;
import com.cazka.session.lockerstate.infrastructure.LockerOperationalStateJpaEntity;
import com.cazka.session.session.api.dto.CompleteSessionRequest;
import com.cazka.session.session.api.dto.CompleteSessionResponse;
import com.cazka.session.session.api.dto.SessionContextResponse;
import com.cazka.session.session.api.dto.SessionDetailResponse;
import com.cazka.session.session.api.dto.StartSessionRequest;
import com.cazka.session.session.api.dto.StartSessionResponse;
import com.cazka.session.session.application.SessionLifecycleService;
import com.cazka.session.session.application.SessionQueryAndExportService;
import com.cazka.session.session.infrastructure.ChargingSessionJpaEntity;
import com.cazka.session.tapevent.api.dto.RecordTapEventRequest;
import com.cazka.session.tapevent.infrastructure.TapEventJpaEntity;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1")
public class SessionInternalController {

    private final SessionLifecycleService lifecycleService;
    private final LockerStateAndTapEventService lockerStateAndTapEventService;
    private final SessionQueryAndExportService queryAndExportService;

    public SessionInternalController(
            SessionLifecycleService lifecycleService,
            LockerStateAndTapEventService lockerStateAndTapEventService,
            SessionQueryAndExportService queryAndExportService) {
        this.lifecycleService = lifecycleService;
        this.lockerStateAndTapEventService = lockerStateAndTapEventService;
        this.queryAndExportService = queryAndExportService;
    }

    @GetMapping("/sessions/check-context")
    public ResponseEntity<SessionContextResponse> checkContext(
            @RequestParam(name = "cardUidHash", required = false) String cardUidHash,
            @RequestParam(name = "cardId", required = false) UUID cardId,
            @RequestParam(name = "lockerId") UUID lockerId) {
        SessionLifecycleService.SessionContextResult res =
                lifecycleService.checkContext(cardUidHash, cardId, lockerId);
        SessionDetailResponse activeDto =
                res.getActiveSession() != null
                        ? SessionDetailResponse.fromEntity(
                                res.getActiveSession(),
                                queryAndExportService.resolveMaskedCardHash(
                                        res.getActiveSession().getCardId()))
                        : null;
        return ResponseEntity.ok(
                new SessionContextResponse(
                        res.getDeterminedAction(),
                        res.isCanProceed(),
                        res.getRejectionCode(),
                        activeDto));
    }

    @PostMapping("/sessions/start")
    public ResponseEntity<StartSessionResponse> startSession(
            @Valid @RequestBody StartSessionRequest request) {
        ChargingSessionJpaEntity created =
                lifecycleService.startSession(
                        request.getCardId(),
                        request.getCardUidHash(),
                        request.getStationId(),
                        request.getLockerId(),
                        request.getDeviceId(),
                        request.getTariffId(),
                        request.getIdempotencyKey());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        new StartSessionResponse(
                                created.getId(), created.getStatus(), created.getStartTime()));
    }

    @PostMapping("/sessions/{sessionId}/complete")
    public ResponseEntity<CompleteSessionResponse> completeSession(
            @PathVariable("sessionId") UUID sessionId,
            @Valid @RequestBody CompleteSessionRequest request) {
        ChargingSessionJpaEntity completed =
                lifecycleService.completeSession(
                        sessionId,
                        request.getEndTime(),
                        request.getFinalMeterWh(),
                        request.getFinalMeterRecordedAt(),
                        request.getTotalEnergyWh(),
                        request.getDurationSeconds(),
                        request.getBaseCostRp(),
                        request.getRentalCostRp(),
                        request.getEnergyCostRp(),
                        request.getTotalCostRp(),
                        request.getEstimatedPlnCostRp(),
                        request.getIdempotencyKey(),
                        request.getCardUidHash());
        return ResponseEntity.ok(
                new CompleteSessionResponse(
                        completed.getId(),
                        completed.getStatus(),
                        completed.getDurationSeconds(),
                        completed.getTotalCostRp(),
                        completed.getEndTime()));
    }

    @PostMapping("/sessions/{sessionId}/force-close")
    public ResponseEntity<CompleteSessionResponse> forceCloseSession(
            @PathVariable("sessionId") UUID sessionId) {
        ChargingSessionJpaEntity closed = lifecycleService.forceCloseSession(sessionId);
        return ResponseEntity.ok(
                new CompleteSessionResponse(
                        closed.getId(),
                        closed.getStatus(),
                        closed.getDurationSeconds(),
                        closed.getTotalCostRp(),
                        closed.getEndTime()));
    }

    @PostMapping("/locker-states/hardware-event")
    public ResponseEntity<RealtimeLockerStateResponse> recordHardwareEvent(
            @Valid @RequestBody HardwareStateUpdateRequest request) {
        LockerOperationalStateJpaEntity updated =
                lockerStateAndTapEventService.recordHardwareState(
                        request.getLockerId(),
                        request.getStationId(),
                        request.getDeviceId(),
                        request.getDoorState(),
                        request.getLockState(),
                        request.getRelayState(),
                        request.getInitialMeterWh(),
                        request.getOccurredAt());
        return ResponseEntity.ok(RealtimeLockerStateResponse.fromEntity(updated));
    }

    @PostMapping("/tap-events")
    public ResponseEntity<TapEventRecordedResponse> recordTapEvent(
            @Valid @RequestBody RecordTapEventRequest request) {
        TapEventJpaEntity saved =
                lockerStateAndTapEventService.recordTapEvent(
                        request.getDeviceId(),
                        request.getLockerId(),
                        request.getStationId(),
                        request.getCardUidHash(),
                        request.getCardId(),
                        request.getTapType(),
                        request.getResult(),
                        request.getMessage(),
                        request.getIdempotencyKey());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(
                        new TapEventRecordedResponse(
                                saved.getId(),
                                saved.getTapType().name(),
                                saved.getResult(),
                                saved.getCreatedAt()));
    }

    public static class TapEventRecordedResponse {

        private final UUID id;
        private final String tapType;
        private final String result;
        private final Instant createdAt;

        public TapEventRecordedResponse(UUID id, String tapType, String result, Instant createdAt) {
            this.id = id;
            this.tapType = tapType;
            this.result = result;
            this.createdAt = createdAt;
        }

        public UUID getId() {
            return id;
        }

        public String getTapType() {
            return tapType;
        }

        public String getResult() {
            return result;
        }

        public Instant getCreatedAt() {
            return createdAt;
        }
    }
}
