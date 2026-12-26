package local.bravia.keyremap;

final class MappingPolicy {
    enum Status { PAUSED, AWAITING_AUTHORIZATION, CONNECTING, TARGET_UNAVAILABLE, ACTIVE }

    static Status status(boolean enabled, boolean authorized, boolean connected, boolean available) {
        if (!enabled) return Status.PAUSED;
        if (!authorized) return Status.AWAITING_AUTHORIZATION;
        if (!available) return Status.TARGET_UNAVAILABLE;
        return connected ? Status.ACTIVE : Status.CONNECTING;
    }

    static String language(String value) {
        if ("zh".equals(value) || "en".equals(value)) return value;
        return "system";
    }

    static String displayLanguage(String preference, String systemLanguage) {
        String selected = language(preference);
        if (!"system".equals(selected)) return selected;
        return "zh".equals(systemLanguage) ? "zh" : "en";
    }
}
