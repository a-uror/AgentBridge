package com.agentbridge.agent.tools;

import com.agentbridge.agent.McpServerClient;
import com.agentbridge.agent.bob.BobApiClient;
import com.agentbridge.agent.bob.BobRequest;
import com.agentbridge.agent.bob.BobResult;
import com.agentbridge.agent.bob.BobSandbox;
import dev.langchain4j.agent.tool.Tool;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * LangChain4j {@code @Tool} that drives IBM Bob to build, update, or remove
 * enterprise API features at runtime — the BUILD layer of AgentBridge.
 *
 * <p>When the user says <em>"Add order cancellation"</em>, the LLM selects this
 * tool and calls {@link #developFeature(String, String)}, which:
 * <ol>
 *   <li>Validates the action against the allowed-actions list (security)</li>
 *   <li>Sends the request to IBM Bob via {@link BobApiClient}</li>
 *   <li>Waits for Bob to generate/modify/remove the code</li>
 *   <li>Automatically triggers a tool-registry refresh so the new endpoint
 *       appears in the dashboard immediately (no manual refresh needed)</li>
 *   <li>Returns a structured summary to the LLM for natural-language presentation</li>
 * </ol>
 *
 * <p>This is the "money shot" for the IBM Dev Day hackathon demo:
 * the agent builds a feature using Bob and immediately uses that feature — all
 * in one conversation.
 *
 * <p>Demo flow:
 * <pre>
 *   User:  "Add an order cancellation endpoint with status validation"
 *   Agent: [calls developFeature("create", "Add POST /orders/{id}/cancel...")]
 *   Bob:   generates OrderResource.java + test
 *   Agent: [calls refreshToolRegistry automatically]
 *   Agent: "✓ IBM Bob created the cancelOrder endpoint. It is now available as a tool."
 *   User:  "Cancel order 1001"
 *   Agent: [calls cancelOrder(1001)] "Order 1001 has been cancelled."
 * </pre>
 */
@ApplicationScoped
public class DevelopmentTool {

    private static final Logger log = LoggerFactory.getLogger(DevelopmentTool.class);

    @Inject
    BobApiClient bobClient;

    @Inject
    BobSandbox bobSandbox;

    @Inject
    @RestClient
    McpServerClient mcpServerClient;

    @Tool("""
            Use this tool to build, update, remove, or fix enterprise API features using IBM Bob.
            Actions (use exactly one):
              create  — generate a new endpoint, entity, or feature from scratch
              update  — modify an existing endpoint or class
              remove  — delete a deprecated endpoint or file
              fix     — repair a bug in existing code
              test    — generate unit tests for an existing endpoint

            Always provide a clear, specific description of what to build.
            This tool automatically refreshes the MCP tool registry after generation,
            so new endpoints appear as tools immediately without manual refresh.

            Example calls (action, description):
              developFeature("create", "Add POST /orders/{id}/cancel endpoint that sets status to CANCELLED with optimistic locking")
              developFeature("remove", "Remove deprecated GET /v1/customers endpoint from CustomerResource")
              developFeature("test",   "Generate JUnit 5 tests for OrderResource cancel endpoint")
              developFeature("fix",    "Fix NullPointerException in OrderResource.getOrder when order not found")
            """)
    public String developFeature(String action, String description) {
        log.info("developFeature: action='{}' description='{}'", action, description);

        // Security: validate action before passing to Bob
        try {
            bobSandbox.validateAction(action);
        } catch (SecurityException e) {
            log.warn("developFeature blocked: {}", e.getMessage());
            return "Cannot proceed — invalid action: " + e.getMessage();
        }

        // Call IBM Bob (HTTP API, with automatic demo-mode fallback)
        BobRequest request = new BobRequest(action, description, null);
        BobResult result = bobClient.generate(request);

        if (!result.isSuccess()) {
            log.warn("Bob generation failed: {}", result.getErrorMessage());
            return "IBM Bob failed to complete the task: " + result.getErrorMessage();
        }

        log.info("Bob completed '{}': {} file(s) affected", action, result.getFiles().size());

        // Auto-refresh the MCP tool registry so new endpoints appear immediately
        String refreshNote = autoRefresh();

        String filesInfo = result.getFiles().isEmpty()
                ? "no files modified"
                : String.join(", ", result.getFiles());

        return String.format(
                "✓ IBM Bob completed '%s' successfully.\n" +
                "Files: %s\n" +
                "Summary: %s\n%s",
                action, filesInfo,
                result.getSummary() != null ? result.getSummary() : "Done",
                refreshNote
        );
    }

    private String autoRefresh() {
        try {
            var refreshResult = mcpServerClient.refresh();
            log.info("Auto-refresh after Bob generation: {}", refreshResult);
            return "Tool registry refreshed automatically. " + refreshResult;
        } catch (Exception e) {
            log.warn("Auto-refresh failed after Bob generation: {}", e.getMessage());
            return "(Tool registry refresh failed — click Refresh in the dashboard to update manually)";
        }
    }
}
