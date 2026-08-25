package com.agentbridge.agent.llm;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.ChatMemoryProvider;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-session message windows shared across chat requests (keyed by {@code @MemoryId}).
 */
@ApplicationScoped
public class SessionChatMemoryProvider implements ChatMemoryProvider {

    private final Map<Object, ChatMemory> memories = new ConcurrentHashMap<>();

    @ConfigProperty(name = "agentbridge.llm.memory-window", defaultValue = "20")
    int memoryWindow;

    @Override
    public ChatMemory get(Object memoryId) {
        return memories.computeIfAbsent(memoryId, id ->
                MessageWindowChatMemory.builder()
                        .id(id)
                        .maxMessages(memoryWindow)
                        .build());
    }

    /** Drops a session window (e.g. when the UI starts a new chat). */
    public void clear(Object memoryId) {
        if (memoryId != null) {
            memories.remove(memoryId);
        }
    }
}
