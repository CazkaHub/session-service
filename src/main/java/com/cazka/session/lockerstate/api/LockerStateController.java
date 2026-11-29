package com.cazka.session.lockerstate.api;

import com.cazka.session.common.response.ApiResponse;
import com.cazka.session.lockerstate.api.dto.RealtimeLockerStateResponse;
import com.cazka.session.lockerstate.application.LockerStateAndTapEventService;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/stations")
public class LockerStateController {

    private final LockerStateAndTapEventService lockerStateService;
    private final Clock clock;

    public LockerStateController(LockerStateAndTapEventService lockerStateService, Clock clock) {
        this.lockerStateService = lockerStateService;
        this.clock = clock;
    }

    @GetMapping("/{stationId}/realtime-states")
    public ResponseEntity<ApiResponse<List<RealtimeLockerStateResponse>>> getRealtimeStates(
            @PathVariable("stationId") UUID stationId) {
        List<RealtimeLockerStateResponse> items =
                lockerStateService.listByStation(stationId).stream()
                        .map(RealtimeLockerStateResponse::fromEntity)
                        .toList();
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "SUCCESS",
                        "Status operasional locker berhasil diambil",
                        items,
                        clock.instant()));
    }
}
