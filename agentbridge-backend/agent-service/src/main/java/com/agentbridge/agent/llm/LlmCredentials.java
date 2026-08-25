package com.agentbridge.agent.llm;

/**
 * Per-request LLM connection settings supplied by the dashboard user.
 *
 * <p>The API key is required. Base URL and model fall back to server defaults
 * when the client omits them.
 */
public record LlmCredentials(String apiKey, String baseUrl, String model) {

    public LlmCredentials {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("LLM API key is required");
        }
        apiKey = apiKey.trim();
        baseUrl = blankToNull(baseUrl);
        model = blankToNull(model);
    }

    public static LlmCredentials of(String apiKey, String baseUrl, String model) {
        return new LlmCredentials(apiKey, baseUrl, model);
    }

    public String resolvedBaseUrl(String defaultBaseUrl) {
        return baseUrl != null ? normalizeBaseUrl(baseUrl) : normalizeBaseUrl(defaultBaseUrl);
    }

    public String resolvedModel(String defaultModel) {
        return model != null ? model : defaultModel;
    }

    /** Mask for logs: show only a short suffix. */
    public String maskedKey() {
        if (apiKey.length() <= 4) {
            return "****";
        }
        return "…" + apiKey.substring(apiKey.length() - 4);
    }

    static String normalizeBaseUrl(String url) {
        if (url == null || url.isBlank()) {
            return "https://api.openai.com/v1/";
        }
        String trimmed = url.trim();
        return trimmed.endsWith("/") ? trimmed : trimmed + "/";
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
