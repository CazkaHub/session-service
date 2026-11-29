package com.cazka.session.session.application;

import com.cazka.session.config.SessionProperties;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SessionTimeoutScheduler {

    private final SessionLifecycleService sessionLifecycleService;
    private final SessionProperties properties;

    public SessionTimeoutScheduler(
            SessionLifecycleService sessionLifecycleService, SessionProperties properties) {
        this.sessionLifecycleService = sessionLifecycleService;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${cazka.session.timeout-poll-interval-ms:10000}")
    public void processTimeouts() {
        if (!properties.getSession().isTimeoutSchedulerEnabled()) {
            return;
        }
        sessionLifecycleService.cancelTimedOutUnclosedSessions();
    }
}
