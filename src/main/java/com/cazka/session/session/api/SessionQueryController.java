package com.cazka.session.session.api;

import com.cazka.session.common.response.ApiResponse;
import com.cazka.session.common.response.PageMeta;
import com.cazka.session.session.api.dto.SessionDetailResponse;
import com.cazka.session.session.application.SessionQueryAndExportService;
import com.cazka.session.session.infrastructure.ChargingSessionJpaEntity;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sessions")
public class SessionQueryController {

    private final SessionQueryAndExportService queryAndExportService;
    private final Clock clock;

    public SessionQueryController(SessionQueryAndExportService queryAndExportService, Clock clock) {
        this.queryAndExportService = queryAndExportService;
        this.clock = clock;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SessionDetailResponse>>> listSessions(
            @RequestParam(name = "startDate", required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate startDate,
            @RequestParam(name = "endDate", required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate endDate,
            @RequestParam(name = "stationId", required = false) UUID stationId,
            @RequestParam(name = "cardId", required = false) UUID cardId,
            @RequestParam(name = "status", required = false) String status,
            @RequestParam(name = "page", required = false) Integer page,
            @RequestParam(name = "limit", required = false) Integer limit) {
        Page<ChargingSessionJpaEntity> result =
                queryAndExportService.listSessions(
                        startDate, endDate, stationId, cardId, status, page, limit);
        List<SessionDetailResponse> items =
                result.getContent().stream()
                        .map(s ->
                                SessionDetailResponse.fromEntity(
                                        s,
                                        queryAndExportService.resolveMaskedCardHash(s.getCardId())))
                        .toList();
        PageMeta meta =
                new PageMeta(
                        result.getNumber() + 1,
                        result.getSize(),
                        result.getTotalElements(),
                        result.getTotalPages());
        return ResponseEntity.ok(
                ApiResponse.okPaged(
                        "SUCCESS", "Daftar sesi berhasil diambil", items, meta, clock.instant()));
    }

    @GetMapping("/export-csv")
    public ResponseEntity<byte[]> exportCsv(
            @RequestParam(name = "startDate", required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate startDate,
            @RequestParam(name = "endDate", required = false)
                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate endDate,
            @RequestParam(name = "stationId", required = false) UUID stationId,
            @RequestParam(name = "cardId", required = false) UUID cardId,
            @RequestParam(name = "status", required = false) String status) {
        String csv = queryAndExportService.exportCsv(startDate, endDate, stationId, cardId, status);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(
                ContentDisposition.attachment().filename("cazka-sessions.csv").build());
        return ResponseEntity.ok().headers(headers).body(csv.getBytes(StandardCharsets.UTF_8));
    }

    @GetMapping("/{sessionId}")
    public ResponseEntity<ApiResponse<SessionDetailResponse>> getSessionDetail(
            @PathVariable("sessionId") UUID sessionId) {
        ChargingSessionJpaEntity entity = queryAndExportService.getSessionById(sessionId);
        SessionDetailResponse data =
                SessionDetailResponse.fromEntity(
                        entity, queryAndExportService.resolveMaskedCardHash(entity.getCardId()));
        return ResponseEntity.ok(
                ApiResponse.ok("SUCCESS", "Detail sesi berhasil diambil", data, clock.instant()));
    }
}
