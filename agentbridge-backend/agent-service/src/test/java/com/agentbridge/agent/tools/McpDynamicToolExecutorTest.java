package com.agentbridge.agent.tools;

import com.agentbridge.agent.McpServerClient;
import com.agentbridge.agent.ToolCallRecorder;
import com.agentbridge.agent.model.ToolCallRequest;
import com.agentbridge.agent.model.ToolCallResponse;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import org.junit.jupiter.api.BeforeEach;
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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class McpDynamicToolExecutorTest {

    @Mock
    private McpServerClient mcpServerClient;

    private final ToolCallRecorder recorder = new ToolCallRecorder();
    private McpDynamicToolExecutor executor;

    @BeforeEach
    void setUp() throws Exception {
        executor = new McpDynamicToolExecutor();
        inject(executor, "mcpServerClient", mcpServerClient);
        inject(executor, "toolCallRecorder", recorder);
    }

    @Test
    void parsesArgumentsCallsMcpAndRecordsName() {
        recorder.begin();
        ToolCallResponse response = new ToolCallResponse();
        response.setError(false);
        response.setContent(List.of(Map.of("type", "text", "text", "{\"id\":1001}")));
        when(mcpServerClient.callTool(anyString(), any())).thenReturn(response);

        String result = executor.execute(
                ToolExecutionRequest.builder()
                        .name("getOrder")
                        .arguments("{\"id\":1001}")
                        .build(),
                "session-1"
        );

        ArgumentCaptor<ToolCallRequest> captor = ArgumentCaptor.forClass(ToolCallRequest.class);
        verify(mcpServerClient).callTool(anyString(), captor.capture());
        assertThat(captor.getValue().getToolName()).isEqualTo("getOrder");
        assertThat(((Number) captor.getValue().getArguments().get("id")).intValue()).isEqualTo(1001);
        assertThat(result).contains("1001");
        assertThat(recorder.snapshot()).containsExactly("getOrder");
        recorder.end();
    }

    @Test
    void emptyArgumentsBecomeEmptyMap() {
        assertThat(executor.parseArguments(null)).isEmpty();
        assertThat(executor.parseArguments("{}")).isEmpty();
    }

    private static void inject(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }
}
