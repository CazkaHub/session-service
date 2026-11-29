package com.cazka.session.common.util;

public final class UidHashMasker {

    private UidHashMasker() {}

    public static String mask(String uidHash) {
        if (uidHash == null || uidHash.isBlank()) {
            return null;
        }
        String trimmed = uidHash.trim();
        if (trimmed.length() <= 10) {
            return "****";
        }
        return trimmed.substring(0, 6) + "..." + trimmed.substring(trimmed.length() - 4);
    }
}
