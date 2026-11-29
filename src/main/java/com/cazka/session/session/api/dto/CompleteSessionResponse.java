package com.cazka.session.session.api.dto;

import com.cazka.session.session.domain.SessionStatus;
import java.time.Instant;
import java.util.UUID;

public class CompleteSessionResponse {

    private final UUID sessionId;
    private final SessionStatus status;
    private final int durationSeconds;
    private final long totalCostRp;
    private final Instant endTime;

    public CompleteSessionResponse(
            UUID sessionId,
            SessionStatus status,
            int durationSeconds,
            long totalCostRp,
            Instant endTime) {
        this.sessionId = sessionId;
        this.status = status;
        this.durationSeconds = durationSeconds;
        this.totalCostRp = totalCostRp;
        this.endTime = endTime;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public long getTotalCostRp() {
        return totalCostRp;
    }

    public Instant getEndTime() {
        return endTime;
    }
}
