package com.agentbridge.agent.health;

import com.agentbridge.agent.llm.AgentChatService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

/**
 * Readiness for agent-service itself. LLM calls require a per-request user API key,
 * so this check does not probe an external provider.
 */
@Readiness
@ApplicationScoped
public class LlmConfigHealthCheck implements HealthCheck {

    @Inject
    AgentChatService agentChatService;

    @Override
    public HealthCheckResponse call() {
        return HealthCheckResponse.named("llm-config")
                .up()
                .withData("mode", "user-provided-key")
                .withData("defaultBaseUrl", agentChatService.defaultBaseUrl())
                .withData("defaultModel", agentChatService.defaultModel())
                .build();
    }
}
