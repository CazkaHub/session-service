package com.cazka.session.session.api.dto;

import com.cazka.session.tapevent.domain.TapType;

public class SessionContextResponse {

    private final TapType determinedAction;
    private final boolean canProceed;
    private final String rejectionCode;
    private final SessionDetailResponse activeSession;

    public SessionContextResponse(
            TapType determinedAction,
            boolean canProceed,
            String rejectionCode,
            SessionDetailResponse activeSession) {
        this.determinedAction = determinedAction;
        this.canProceed = canProceed;
        this.rejectionCode = rejectionCode;
        this.activeSession = activeSession;
    }

    public TapType getDeterminedAction() {
        return determinedAction;
    }

    public boolean isCanProceed() {
        return canProceed;
    }

    public String getRejectionCode() {
        return rejectionCode;
    }

    public SessionDetailResponse getActiveSession() {
        return activeSession;
    }
}
