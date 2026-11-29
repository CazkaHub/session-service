package com.cazka.session.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cazka")
public class SessionProperties {

    private final Security security = new Security();
    private final SessionConfig session = new SessionConfig();

    public Security getSecurity() {
        return security;
    }

    public SessionConfig getSession() {
        return session;
    }

    public static class Security {

        private final Jwt jwt = new Jwt();

        public Jwt getJwt() {
            return jwt;
        }
    }

    public static class Jwt {

        private String issuer = "cazka-auth-service";
        private String publicKey;

        public String getIssuer() {
            return issuer;
        }

        public void setIssuer(String issuer) {
            this.issuer = issuer;
        }

        public String getPublicKey() {
            return publicKey;
        }

        public void setPublicKey(String publicKey) {
            this.publicKey = publicKey;
        }
    }

    public static class SessionConfig {

        private long doorCloseTimeoutSeconds = 60L;
        private long timeoutPollIntervalMs = 10000L;
        private boolean timeoutSchedulerEnabled = true;
        private int defaultPageSize = 20;
        private int maxPageSize = 100;
        private int maxExportRangeDays = 365;

        public long getDoorCloseTimeoutSeconds() {
            return doorCloseTimeoutSeconds;
        }

        public void setDoorCloseTimeoutSeconds(long doorCloseTimeoutSeconds) {
            this.doorCloseTimeoutSeconds = doorCloseTimeoutSeconds;
        }

        public long getTimeoutPollIntervalMs() {
            return timeoutPollIntervalMs;
        }

        public void setTimeoutPollIntervalMs(long timeoutPollIntervalMs) {
            this.timeoutPollIntervalMs = timeoutPollIntervalMs;
        }

        public boolean isTimeoutSchedulerEnabled() {
            return timeoutSchedulerEnabled;
        }

        public void setTimeoutSchedulerEnabled(boolean timeoutSchedulerEnabled) {
            this.timeoutSchedulerEnabled = timeoutSchedulerEnabled;
        }

        public int getDefaultPageSize() {
            return defaultPageSize;
        }

        public void setDefaultPageSize(int defaultPageSize) {
            this.defaultPageSize = defaultPageSize;
        }

        public int getMaxPageSize() {
            return maxPageSize;
        }

        public void setMaxPageSize(int maxPageSize) {
            this.maxPageSize = maxPageSize;
        }

        public int getMaxExportRangeDays() {
            return maxExportRangeDays;
        }

        public void setMaxExportRangeDays(int maxExportRangeDays) {
            this.maxExportRangeDays = maxExportRangeDays;
        }
    }
}
