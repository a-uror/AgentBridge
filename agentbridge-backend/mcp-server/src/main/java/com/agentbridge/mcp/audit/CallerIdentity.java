package com.agentbridge.mcp.audit;

import java.util.Locale;

/**
 * Allowed {@code X-Caller} values for audit identity.
 * Anything missing or unrecognised is {@code unknown} — never guessed as form or agent.
 */
public final class CallerIdentity {

    public static final String AGENT = "agent";
    public static final String FORM = "form";
    public static final String UNKNOWN = "unknown";

    private CallerIdentity() {}

    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return UNKNOWN;
        }
        String value = raw.trim().toLowerCase(Locale.ROOT);
        if (AGENT.equals(value) || FORM.equals(value)) {
            return value;
        }
        return UNKNOWN;
    }
}
