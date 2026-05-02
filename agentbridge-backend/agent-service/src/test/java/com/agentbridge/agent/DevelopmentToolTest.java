package com.agentbridge.agent;

import com.agentbridge.agent.bob.BobApiClient;
import com.agentbridge.agent.bob.BobRequest;
import com.agentbridge.agent.bob.BobResult;
import com.agentbridge.agent.bob.BobSandbox;
import com.agentbridge.agent.tools.DevelopmentTool;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for {@link DevelopmentTool} — verifies that the agent's
 * IBM Bob integration calls the correct services and handles results correctly.
 *
 * <p>Uses Mockito to avoid CDI container and live Bob/MCP connections.
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("DevelopmentTool — @Tool developFeature")
class DevelopmentToolTest {

    @Mock
    private BobApiClient bobClient;

    @Mock
    private BobSandbox bobSandbox;

    @Mock
    private com.agentbridge.agent.McpServerClient mcpServerClient;

    private DevelopmentTool tool;

    @BeforeEach
    void setUp() throws Exception {
        tool = new DevelopmentTool();
        inject(tool, "bobClient", bobClient);
        inject(tool, "bobSandbox", bobSandbox);
        inject(tool, "mcpServerClient", mcpServerClient);
    }

    // ── success path ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("calls BobApiClient.generate() with correct action and description")
    void callsBobClientWithCorrectParams() {
        when(bobClient.generate(any()))
                .thenReturn(BobResult.success(List.of("OrderResource.java"), "Created cancel endpoint"));
        when(mcpServerClient.refresh()).thenReturn(Map.of("added", 1, "removed", 0, "total", 7));

        tool.developFeature("create", "Add POST /orders/{id}/cancel endpoint");

        ArgumentCaptor<BobRequest> captor = ArgumentCaptor.forClass(BobRequest.class);
        verify(bobClient).generate(captor.capture());

        BobRequest sent = captor.getValue();
        assertThat(sent.getAction()).isEqualTo("create");
        assertThat(sent.getDescription()).isEqualTo("Add POST /orders/{id}/cancel endpoint");
    }

    @Test
    @DisplayName("triggers MCP registry refresh automatically after successful Bob generation")
    void triggersRefreshAfterSuccess() {
        when(bobClient.generate(any()))
                .thenReturn(BobResult.success(List.of("OrderResource.java"), "Done"));
        when(mcpServerClient.refresh()).thenReturn(Map.of("added", 1));

        tool.developFeature("create", "Add cancel endpoint");

        verify(mcpServerClient, times(1)).refresh();
    }

    @Test
    @DisplayName("returns success summary containing file names and Bob summary")
    void returnsSuccessSummary() {
        when(bobClient.generate(any()))
                .thenReturn(BobResult.success(
                        List.of("OrderResource.java", "OrderResourceTest.java"),
                        "Generated cancel endpoint with unit test"
                ));
        when(mcpServerClient.refresh()).thenReturn(Map.of("added", 1));

        String result = tool.developFeature("create", "Add cancel endpoint");

        assertThat(result).contains("✓");
        assertThat(result).contains("create");
        assertThat(result).contains("OrderResource.java");
        assertThat(result).contains("Generated cancel endpoint");
    }

    @Test
    @DisplayName("result still succeeds even when auto-refresh throws")
    void handlesRefreshFailureGracefully() {
        when(bobClient.generate(any()))
                .thenReturn(BobResult.success(List.of("OrderResource.java"), "Done"));
        when(mcpServerClient.refresh()).thenThrow(new RuntimeException("mcp-server down"));

        String result = tool.developFeature("create", "Add cancel endpoint");

        // Should not throw — result still contains success indicator
        assertThat(result).contains("✓");
        assertThat(result).contains("refresh failed");
    }

    // ── failure path ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("returns error message when Bob reports failure")
    void returnsErrorOnBobFailure() {
        when(bobClient.generate(any()))
                .thenReturn(BobResult.failure("Compilation error in generated code"));

        String result = tool.developFeature("create", "Add cancel endpoint");

        assertThat(result).contains("Bob failed");
        assertThat(result).contains("Compilation error in generated code");
        verify(mcpServerClient, never()).refresh();
    }

    // ── sandbox validation ────────────────────────────────────────────────────

    @Test
    @DisplayName("returns error and never calls Bob when action is invalid")
    void blocksInvalidAction() {
        doThrow(new SecurityException("Unknown Bob action: 'hack'"))
                .when(bobSandbox).validateAction("hack");

        String result = tool.developFeature("hack", "Do something bad");

        assertThat(result).contains("Cannot proceed");
        assertThat(result).contains("hack");
        verify(bobClient, never()).generate(any());
    }

    @Test
    @DisplayName("validates the action through BobSandbox before calling Bob")
    void validatesActionBeforeCallingBob() {
        when(bobClient.generate(any()))
                .thenReturn(BobResult.success(List.of(), "Done"));
        when(mcpServerClient.refresh()).thenReturn(Map.of());

        tool.developFeature("remove", "Remove deprecated endpoint");

        verify(bobSandbox).validateAction("remove");
        verify(bobClient).generate(any());
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Class<?> clazz = target.getClass();
        while (clazz != null) {
            try {
                Field f = clazz.getDeclaredField(fieldName);
                f.setAccessible(true);
                f.set(target, value);
                return;
            } catch (NoSuchFieldException e) {
                clazz = clazz.getSuperclass();
            }
        }
        throw new NoSuchFieldException("Field '" + fieldName + "' not found in " + target.getClass());
    }
}
