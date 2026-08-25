package com.agentbridge.agent.llm;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LlmCredentialsTest {

    @Test
    void requiresApiKey() {
        assertThatThrownBy(() -> LlmCredentials.of("  ", null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("required");
    }

    @Test
    void resolvesDefaultsAndNormalizesBaseUrl() {
        LlmCredentials creds = LlmCredentials.of("sk-test-key", null, null);
        assertThat(creds.resolvedBaseUrl("https://api.example.com/v1"))
                .isEqualTo("https://api.example.com/v1/");
        assertThat(creds.resolvedModel("gpt-4o-mini")).isEqualTo("gpt-4o-mini");
    }

    @Test
    void prefersClientOverrides() {
        LlmCredentials creds = LlmCredentials.of(
                "sk-test-key",
                "https://custom.example/v1",
                "my-model");
        assertThat(creds.resolvedBaseUrl("https://api.openai.com/v1/"))
                .isEqualTo("https://custom.example/v1/");
        assertThat(creds.resolvedModel("gpt-4o-mini")).isEqualTo("my-model");
    }

    @Test
    void masksKey() {
        assertThat(LlmCredentials.of("sk-abcdefgh", null, null).maskedKey())
                .isEqualTo("…efgh");
    }
}
