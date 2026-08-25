package com.agentbridge.agent.llm;

import com.agentbridge.agent.AgentBridgeAssistant;
import com.agentbridge.agent.tools.McpDynamicToolProvider;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

/**
 * Builds a per-request OpenAI-compatible chat model using the caller's API key,
 * then runs the AgentBridge assistant with shared session memory and MCP tools.
 */
@ApplicationScoped
public class AgentChatService {

    private static final Logger log = LoggerFactory.getLogger(AgentChatService.class);

    @Inject
    McpDynamicToolProvider toolProvider;

    @Inject
    SessionChatMemoryProvider memoryProvider;

    @ConfigProperty(name = "agentbridge.llm.base-url", defaultValue = "https://api.openai.com/v1/")
    String defaultBaseUrl;

    @ConfigProperty(name = "agentbridge.llm.chat-model", defaultValue = "gpt-4o-mini")
    String defaultModel;

    @ConfigProperty(name = "agentbridge.llm.temperature", defaultValue = "0.1")
    double temperature;

    @ConfigProperty(name = "agentbridge.llm.timeout", defaultValue = "120s")
    Duration timeout;

    @ConfigProperty(name = "agentbridge.llm.log-requests", defaultValue = "false")
    boolean logRequests;

    @ConfigProperty(name = "agentbridge.llm.log-responses", defaultValue = "false")
    boolean logResponses;

    public String chat(String sessionId, String message, LlmCredentials credentials) {
        String baseUrl = credentials.resolvedBaseUrl(defaultBaseUrl);
        String model = credentials.resolvedModel(defaultModel);

        log.info("LLM chat – session={} model={} baseUrl={} key={}",
                sessionId, model, baseUrl, credentials.maskedKey());

        ChatLanguageModel chatModel = OpenAiChatModel.builder()
                .apiKey(credentials.apiKey())
                .baseUrl(baseUrl)
                .modelName(model)
                .temperature(temperature)
                .timeout(timeout)
                .logRequests(logRequests)
                .logResponses(logResponses)
                .maxRetries(1)
                .build();

        AgentBridgeAssistant assistant = AiServices.builder(AgentBridgeAssistant.class)
                .chatLanguageModel(chatModel)
                .chatMemoryProvider(memoryProvider)
                .toolProvider(toolProvider)
                .build();

        return assistant.chat(sessionId, message);
    }

    public String defaultBaseUrl() {
        return LlmCredentials.normalizeBaseUrl(defaultBaseUrl);
    }

    public String defaultModel() {
        return defaultModel;
    }
}
