package com.agentbridge.agent;

import com.agentbridge.agent.model.ChatRequest;
import com.agentbridge.agent.model.ChatResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * JAX-RS resource that exposes the AgentBridge chat interface to the dashboard.
 */
@Path("/api")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Chat", description = "Natural-language agent interface")
public class ChatResource {

    private static final Logger log = LoggerFactory.getLogger(ChatResource.class);

    private static final String DEFAULT_SESSION = "default-session";

    @Inject
    AgentBridgeAssistant assistant;

    @Inject
    ToolCallRecorder toolCallRecorder;

    @ConfigProperty(name = "quarkus.langchain4j.ollama.base-url", defaultValue = "http://localhost:11434")
    String ollamaBaseUrl;

    @ConfigProperty(name = "quarkus.langchain4j.ollama.chat-model.model-id", defaultValue = "llama3.1")
    String ollamaModelId;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();

    @POST
    @Path("/chat")
    @Operation(
            summary = "Send a message to the AgentBridge assistant",
            description = "Processes a natural-language message and returns the agent's reply. " +
                          "The agent calls MCP tools as needed to fulfil the request."
    )
    @APIResponse(responseCode = "200", description = "Agent reply")
    @APIResponse(responseCode = "400", description = "Validation error in request")
    @APIResponse(responseCode = "502", description = "Agent / LLM / tool processing failed")
    public Response chat(@Valid ChatRequest chatRequest) {
        String sessionId = chatRequest.getSessionId() != null
                ? chatRequest.getSessionId()
                : DEFAULT_SESSION;

        log.info("Chat request – session={} message='{}'",
                sessionId, chatRequest.getMessage());

        long start = System.currentTimeMillis();
        toolCallRecorder.begin();
        try {
            String reply = assistant.chat(sessionId, chatRequest.getMessage());
            long elapsed = System.currentTimeMillis() - start;

            log.info("Chat reply generated in {}ms tools={}", elapsed, toolCallRecorder.snapshot());

            ChatResponse response = ChatResponse.of(reply, elapsed, toolCallRecorder.snapshot());
            return Response.ok(response).build();

        } catch (Exception e) {
            log.error("Agent processing failed: {}", e.getMessage(), e);
            String detail = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            ChatResponse errorResponse = ChatResponse.error(
                    "I encountered a problem: " + detail,
                    System.currentTimeMillis() - start,
                    toolCallRecorder.snapshot());
            // 502 so the dashboard treats this as a failed turn (Retry), not a normal reply.
            return Response.status(Response.Status.BAD_GATEWAY).entity(errorResponse).build();
        } finally {
            toolCallRecorder.end();
        }
    }

    @GET
    @Path("/health")
    @Operation(summary = "Health check", description = "Returns agent-service status and Ollama provider reachability.")
    public Response health() {
        Map<String, Object> ollama = probeOllama();
        boolean ollamaUp = Boolean.TRUE.equals(ollama.get("reachable"));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", ollamaUp ? "UP" : "DEGRADED");
        body.put("service", "agent-service");
        body.put("version", "1.0.0-SNAPSHOT");
        body.put("llmProvider", "ollama");
        body.put("llmModel", ollamaModelId);
        body.put("ollama", ollama);

        return Response.ok(body).build();
    }

    private Map<String, Object> probeOllama() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("baseUrl", ollamaBaseUrl);
        info.put("model", ollamaModelId);
        try {
            String base = ollamaBaseUrl.endsWith("/")
                    ? ollamaBaseUrl.substring(0, ollamaBaseUrl.length() - 1)
                    : ollamaBaseUrl;
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(base + "/api/tags"))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            boolean reachable = response.statusCode() >= 200 && response.statusCode() < 300;
            info.put("reachable", reachable);
            info.put("httpStatus", response.statusCode());
            String body = response.body() != null ? response.body() : "";
            String modelKey = ollamaModelId.split(":")[0];
            info.put("modelListed", body.contains(modelKey));
        } catch (Exception e) {
            info.put("reachable", false);
            info.put("error", e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
            info.put("modelListed", false);
        }
        return info;
    }
}
