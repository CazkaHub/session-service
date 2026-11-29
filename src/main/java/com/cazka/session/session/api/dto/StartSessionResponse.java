package com.cazka.session.session.api.dto;

import com.cazka.session.session.domain.SessionStatus;
import java.time.Instant;
import java.util.UUID;

public class StartSessionResponse {

    private final UUID sessionId;
    private final SessionStatus status;
    private final Instant startTime;

    public StartSessionResponse(UUID sessionId, SessionStatus status, Instant startTime) {
        this.sessionId = sessionId;
        this.status = status;
        this.startTime = startTime;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public SessionStatus getStatus() {
        return status;
    }

    public Instant getStartTime() {
        return startTime;
    }
}
