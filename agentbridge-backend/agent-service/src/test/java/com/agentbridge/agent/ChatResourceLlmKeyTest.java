package com.agentbridge.agent;

import com.agentbridge.agent.llm.AgentChatService;
import com.agentbridge.agent.llm.LlmCredentials;
import com.agentbridge.agent.model.ChatRequest;
import com.agentbridge.agent.model.ChatResponse;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatResourceLlmKeyTest {

    @Mock
    AgentChatService agentChatService;

    @Mock
    ToolCallRecorder toolCallRecorder;

    ChatResource resource;

    @BeforeEach
    void setUp() {
        resource = new ChatResource();
        resource.agentChatService = agentChatService;
        resource.toolCallRecorder = toolCallRecorder;
    }

    @Test
    void chatWithoutApiKeyReturns401() {
        ChatRequest request = new ChatRequest();
        request.setMessage("list orders");

        Response response = resource.chat(request, null, null, null);

        assertThat(response.getStatus()).isEqualTo(401);
        ChatResponse body = (ChatResponse) response.getEntity();
        assertThat(body.getReply()).contains("X-LLM-API-Key");
        verifyNoInteractions(agentChatService);
    }

    @Test
    void chatWithBlankApiKeyReturns401() {
        ChatRequest request = new ChatRequest();
        request.setMessage("list orders");

        Response response = resource.chat(request, "   ", null, null);

        assertThat(response.getStatus()).isEqualTo(401);
        verifyNoInteractions(agentChatService);
    }

    @Test
    void chatWithApiKeyDelegatesToService() {
        ChatRequest request = new ChatRequest();
        request.setMessage("list orders");
        request.setSessionId("s1");

        when(agentChatService.chat(eq("s1"), eq("list orders"), any(LlmCredentials.class)))
                .thenReturn("here are your orders");
        when(toolCallRecorder.snapshot()).thenReturn(java.util.List.of());

        Response response = resource.chat(request, "sk-test", null, "gpt-4o-mini");

        assertThat(response.getStatus()).isEqualTo(200);
        ChatResponse body = (ChatResponse) response.getEntity();
        assertThat(body.getReply()).isEqualTo("here are your orders");
    }
}
