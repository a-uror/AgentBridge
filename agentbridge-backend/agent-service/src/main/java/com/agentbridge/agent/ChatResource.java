package com.agentbridge.agent;

import com.agentbridge.agent.llm.AgentChatService;
import com.agentbridge.agent.llm.LlmCredentials;
import com.agentbridge.agent.llm.SessionChatMemoryProvider;
import com.agentbridge.agent.model.ChatRequest;
import com.agentbridge.agent.model.ChatResponse;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * JAX-RS resource that exposes the AgentBridge chat interface to the dashboard.
 *
 * <p>Chat requires a user-supplied OpenAI-compatible API key via {@code X-LLM-API-Key}.
 * Optional {@code X-LLM-Base-Url} and {@code X-LLM-Model} override server defaults.
 */
@Path("/api")
@ApplicationScoped
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@Tag(name = "Chat", description = "Natural-language agent interface")
public class ChatResource {

    private static final Logger log = LoggerFactory.getLogger(ChatResource.class);

    public static final String HEADER_API_KEY = "X-LLM-API-Key";
    public static final String HEADER_BASE_URL = "X-LLM-Base-Url";
    public static final String HEADER_MODEL = "X-LLM-Model";

    private static final String DEFAULT_SESSION = "default-session";

    @Inject
    AgentChatService agentChatService; // package-visible for unit tests

    @Inject
    ToolCallRecorder toolCallRecorder; // package-visible for unit tests

    @Inject
    SessionChatMemoryProvider memoryProvider;

    @POST
    @Path("/chat")
    @Operation(
            summary = "Send a message to the AgentBridge assistant",
            description = "Processes a natural-language message and returns the agent's reply. "
                    + "Requires header X-LLM-API-Key (OpenAI-compatible). "
                    + "Optional: X-LLM-Base-Url, X-LLM-Model. "
                    + "The agent calls MCP tools as needed to fulfil the request."
    )
    @APIResponse(responseCode = "200", description = "Agent reply")
    @APIResponse(responseCode = "400", description = "Validation error in request")
    @APIResponse(responseCode = "401", description = "Missing or blank X-LLM-API-Key")
    @APIResponse(responseCode = "502", description = "Agent / LLM / tool processing failed")
    public Response chat(
            @Valid ChatRequest chatRequest,
            @HeaderParam(HEADER_API_KEY) String apiKey,
            @HeaderParam(HEADER_BASE_URL) String baseUrl,
            @HeaderParam(HEADER_MODEL) String model) {

        if (apiKey == null || apiKey.isBlank()) {
            ChatResponse missing = ChatResponse.error(
                    "Add your LLM API key (header " + HEADER_API_KEY + ") before chatting.",
                    0L,
                    java.util.List.of());
            return Response.status(Response.Status.UNAUTHORIZED).entity(missing).build();
        }

        LlmCredentials credentials;
        try {
            credentials = LlmCredentials.of(apiKey, baseUrl, model);
        } catch (IllegalArgumentException e) {
            ChatResponse invalid = ChatResponse.error(e.getMessage(), 0L, java.util.List.of());
            return Response.status(Response.Status.UNAUTHORIZED).entity(invalid).build();
        }

        String sessionId = chatRequest.getSessionId() != null
                ? chatRequest.getSessionId()
                : DEFAULT_SESSION;

        log.info("Chat request – session={} message='{}'",
                sessionId, chatRequest.getMessage());

        long start = System.currentTimeMillis();
        toolCallRecorder.begin();
        try {
            String reply = agentChatService.chat(sessionId, chatRequest.getMessage(), credentials);
            if (reply == null || reply.isBlank()) {
                log.warn("LLM returned empty reply – session={} model hint may be a reasoning model", sessionId);
                reply = "The model returned an empty reply. Try asking again more explicitly, "
                        + "or switch to another Groq model (for example openai/gpt-oss-120b).";
            }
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

    @DELETE
    @Path("/chat/sessions/{sessionId}")
    @Operation(
            summary = "Clear chat memory for a session",
            description = "Drops the LangChain4j message window for the given session id "
                    + "(used when the dashboard starts a new chat)."
    )
    @APIResponse(responseCode = "204", description = "Session memory cleared")
    public Response clearSession(@PathParam("sessionId") String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return Response.status(Response.Status.BAD_REQUEST).build();
        }
        memoryProvider.clear(sessionId.trim());
        log.info("Cleared chat memory for session={}", sessionId.trim());
        return Response.noContent().build();
    }

    @GET
    @Path("/health")
    @Operation(
            summary = "Health check",
            description = "Returns agent-service status. LLM calls use a per-request user API key."
    )
    public Response health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("service", "agent-service");
        body.put("version", "1.0.0-SNAPSHOT");
        body.put("llmMode", "user-provided-key");
        body.put("llmProvider", "openai-compatible");
        body.put("llmModel", agentChatService.defaultModel());
        body.put("llmBaseUrl", agentChatService.defaultBaseUrl());
        return Response.ok(body).build();
    }
}
