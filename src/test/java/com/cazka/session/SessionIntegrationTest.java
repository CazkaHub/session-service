package com.cazka.session;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cazka.session.lockerstate.infrastructure.SpringDataLockerOperationalStateRepository;
import com.cazka.session.session.application.SessionLifecycleService;
import com.cazka.session.session.domain.SessionStatus;
import com.cazka.session.session.infrastructure.ChargingSessionJpaEntity;
import com.cazka.session.session.infrastructure.SpringDataChargingSessionRepository;
import com.cazka.session.support.TestJwtSupport;
import com.cazka.session.tapevent.infrastructure.SpringDataTapEventRepository;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class SessionIntegrationTest {

    private static final String CARD_HASH_1 =
            "1111111111111111111111111111111111111111111111111111111111111111";
    private static final String CARD_HASH_2 =
            "2222222222222222222222222222222222222222222222222222222222222222";

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private SpringDataLockerOperationalStateRepository lockerStateRepository;
    @Autowired private SpringDataTapEventRepository tapEventRepository;
    @Autowired private SpringDataChargingSessionRepository sessionRepository;
    @Autowired private SessionLifecycleService lifecycleService;

    private String operatorToken;

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("cazka.security.jwt.public-key", TestJwtSupport::publicKeyPem);
    }

    @BeforeEach
    void setUp() {
        lockerStateRepository.deleteAll();
        tapEventRepository.deleteAll();
        sessionRepository.deleteAll();
        operatorToken =
                TestJwtSupport.signAccessToken(UUID.randomUUID(), "operator_ses", "OPERATOR");
    }

    @Test
    void fullTapInHardwareEventsTapOutAndPublicReadApisWork() throws Exception {
        UUID stationId = UUID.randomUUID();
        UUID lockerId = UUID.randomUUID();
        UUID otherLockerId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        UUID cardId = UUID.randomUUID();
        UUID otherCardId = UUID.randomUUID();
        UUID tariffId = UUID.randomUUID();

        // INT-SES-01: available locker -> TAP_IN allowed
        mockMvc.perform(
                        get("/internal/v1/sessions/check-context")
                                .param("cardUidHash", CARD_HASH_1)
                                .param("cardId", cardId.toString())
                                .param("lockerId", lockerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.determinedAction").value("TAP_IN"))
                .andExpect(jsonPath("$.canProceed").value(true));

        // INT-SES-02: start session
        MvcResult startRes =
                mockMvc.perform(
                                post("/internal/v1/sessions/start")
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                                {
                                                  "cardId": "%s",
                                                  "cardUidHash": "%s",
                                                  "stationId": "%s",
                                                  "lockerId": "%s",
                                                  "deviceId": "%s",
                                                  "tariffId": "%s",
                                                  "idempotencyKey": "tapin-001"
                                                }
                                                """
                                                        .formatted(
                                                                cardId,
                                                                CARD_HASH_1,
                                                                stationId,
                                                                lockerId,
                                                                deviceId,
                                                                tariffId)))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.status").value("ACTIVE"))
                        .andReturn();

        String sessionId =
                objectMapper
                        .readTree(startRes.getResponse().getContentAsString())
                        .path("sessionId")
                        .asString();

        // Idempotent replay with same key returns same sessionId
        mockMvc.perform(
                        post("/internal/v1/sessions/start")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {
                                          "cardId": "%s",
                                          "cardUidHash": "%s",
                                          "stationId": "%s",
                                          "lockerId": "%s",
                                          "deviceId": "%s",
                                          "tariffId": "%s",
                                          "idempotencyKey": "tapin-001"
                                        }
                                        """
                                                .formatted(
                                                        cardId,
                                                        CARD_HASH_1,
                                                        stationId,
                                                        lockerId,
                                                        deviceId,
                                                        tariffId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sessionId").value(sessionId));

        // INT-SES-01: same card at other locker -> REJECTED_HAS_ACTIVE_SESSION
        mockMvc.perform(
                        get("/internal/v1/sessions/check-context")
                                .param("cardUidHash", CARD_HASH_1)
                                .param("lockerId", otherLockerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canProceed").value(false))
                .andExpect(jsonPath("$.rejectionCode").value("REJECTED_HAS_ACTIVE_SESSION"));

        // INT-SES-01: other card at occupied locker -> REJECTED_NOT_OWNER
        mockMvc.perform(
                        get("/internal/v1/sessions/check-context")
                                .param("cardUidHash", CARD_HASH_2)
                                .param("cardId", otherCardId.toString())
                                .param("lockerId", lockerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.canProceed").value(false))
                .andExpect(jsonPath("$.rejectionCode").value("REJECTED_NOT_OWNER"));

        // INT-SES-01: owner card at same locker -> TAP_OUT allowed
        mockMvc.perform(
                        get("/internal/v1/sessions/check-context")
                                .param("cardUidHash", CARD_HASH_1)
                                .param("lockerId", lockerId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.determinedAction").value("TAP_OUT"))
                .andExpect(jsonPath("$.canProceed").value(true))
                .andExpect(jsonPath("$.activeSession.sessionId").value(sessionId));

        // Hardware state: first door close + relay ON with initialMeterWh
        mockMvc.perform(
                        post("/internal/v1/locker-states/hardware-event")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {
                                          "lockerId": "%s",
                                          "stationId": "%s",
                                          "deviceId": "%s",
                                          "doorState": "CLOSED",
                                          "lockState": "LOCKED",
                                          "relayState": "ON",
                                          "triggerEvent": "RELAY_CHANGED",
                                          "initialMeterWh": 100.00,
                                          "occurredAt": "2026-11-29T10:00:00Z"
                                        }
                                        """
                                                .formatted(lockerId, stationId, deviceId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.occupancyStatus").value("OCCUPIED"))
                .andExpect(jsonPath("$.relayState").value("ON"));

        // INT-SES-03: reject invalid finalMeterWh < initialMeterWh
        mockMvc.perform(
                        post("/internal/v1/sessions/" + sessionId + "/complete")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {
                                          "endTime": "2026-11-29T10:15:00Z",
                                          "finalMeterWh": 50.00,
                                          "durationSeconds": 900,
                                          "baseCostRp": 2000,
                                          "rentalCostRp": 1500,
                                          "energyCostRp": 0,
                                          "totalCostRp": 3500,
                                          "estimatedPlnCostRp": 0,
                                          "idempotencyKey": "tapout-invalid"
                                        }
                                        """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("ERR_INVALID_ENERGY_READING"));

        // INT-SES-03: valid complete
        mockMvc.perform(
                        post("/internal/v1/sessions/" + sessionId + "/complete")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {
                                          "endTime": "2026-11-29T10:15:00Z",
                                          "finalMeterWh": 112.50,
                                          "finalMeterRecordedAt": "2026-11-29T10:15:00Z",
                                          "totalEnergyWh": 12.50,
                                          "durationSeconds": 900,
                                          "baseCostRp": 2000,
                                          "rentalCostRp": 1500,
                                          "energyCostRp": 125,
                                          "totalCostRp": 3625,
                                          "estimatedPlnCostRp": 22,
                                          "idempotencyKey": "tapout-001"
                                        }
                                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.totalCostRp").value(3625));

        // Duplicate complete with different key -> 409 ERR_SESSION_ALREADY_COMPLETED
        mockMvc.perform(
                        post("/internal/v1/sessions/" + sessionId + "/complete")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {
                                          "durationSeconds": 900,
                                          "baseCostRp": 2000,
                                          "rentalCostRp": 1500,
                                          "energyCostRp": 125,
                                          "totalCostRp": 3625,
                                          "estimatedPlnCostRp": 22,
                                          "idempotencyKey": "tapout-002"
                                        }
                                        """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ERR_SESSION_ALREADY_COMPLETED"));

        // API-SES-01: list sessions with PageMeta & X-Request-Id
        mockMvc.perform(
                        get("/api/v1/sessions")
                                .header("Authorization", "Bearer " + operatorToken)
                                .header("X-Request-Id", "req-ses-001"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "req-ses-001"))
                .andExpect(jsonPath("$.meta.totalItems").value(1))
                .andExpect(jsonPath("$.data[0].billingBreakdown.totalCostRp").value(3625));

        // API-SES-03: detail session
        mockMvc.perform(
                        get("/api/v1/sessions/" + sessionId)
                                .header("Authorization", "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cardUidHashMasked").value("111111...1111"))
                .andExpect(jsonPath("$.data.billingBreakdown.rentalCostRp").value(1500));

        // API-SES-02: CSV export + >365 days rejected
        mockMvc.perform(
                        get("/api/v1/sessions/export-csv")
                                .header("Authorization", "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));

        mockMvc.perform(
                        get("/api/v1/sessions/export-csv?startDate=2025-01-01&endDate=2026-12-31")
                                .header("Authorization", "Bearer " + operatorToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR_EXPORT_RANGE_TOO_LARGE"));

        // API-SES-04: realtime states (occupancy stays OCCUPIED until door closed + locked + relay
        // OFF)
        mockMvc.perform(
                        get("/api/v1/stations/" + stationId + "/realtime-states")
                                .header("Authorization", "Bearer " + operatorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].occupancyStatus").value("OCCUPIED"));

        // Hardware reports safe closed & locked -> occupancy becomes AVAILABLE
        mockMvc.perform(
                        post("/internal/v1/locker-states/hardware-event")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {
                                          "lockerId": "%s",
                                          "stationId": "%s",
                                          "deviceId": "%s",
                                          "doorState": "CLOSED",
                                          "lockState": "LOCKED",
                                          "relayState": "OFF",
                                          "triggerEvent": "DOOR_CLOSED"
                                        }
                                        """
                                                .formatted(lockerId, stationId, deviceId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.occupancyStatus").value("AVAILABLE"));

        // INT-SES-04 (DROPPED) must not exist
        mockMvc.perform(patch("/internal/v1/sessions/" + sessionId + "/load-status"))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void forceCloseAndTimeoutCancellationWaiveAllFees() throws Exception {
        UUID stationId = UUID.randomUUID();
        UUID lockerId = UUID.randomUUID();
        UUID deviceId = UUID.randomUUID();
        UUID cardId = UUID.randomUUID();
        UUID tariffId = UUID.randomUUID();

        // Force close test
        ChargingSessionJpaEntity active =
                lifecycleService.startSession(
                        cardId, CARD_HASH_1, stationId, lockerId, deviceId, tariffId, "fc-001");

        mockMvc.perform(post("/internal/v1/sessions/" + active.getId() + "/force-close"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FORCE_CLOSED_ADMIN"))
                .andExpect(jsonPath("$.totalCostRp").value(0));

        // Timeout cancellation test (unclosed session started 120s ago)
        UUID timedOutId = UUID.randomUUID();
        Instant past = Instant.now().minusSeconds(120);
        sessionRepository.saveAndFlush(
                new ChargingSessionJpaEntity(
                        timedOutId,
                        UUID.randomUUID(),
                        stationId,
                        UUID.randomUUID(),
                        deviceId,
                        tariffId,
                        SessionStatus.ACTIVE,
                        past,
                        past,
                        past));

        int cancelled = lifecycleService.cancelTimedOutUnclosedSessions();
        assertThat(cancelled).isEqualTo(1);
        ChargingSessionJpaEntity reloaded = sessionRepository.findById(timedOutId).orElseThrow();
        assertThat(reloaded.getStatus()).isEqualTo(SessionStatus.CANCELLED_TIMEOUT);
        assertThat(reloaded.getTotalCostRp()).isZero();
    }
}
