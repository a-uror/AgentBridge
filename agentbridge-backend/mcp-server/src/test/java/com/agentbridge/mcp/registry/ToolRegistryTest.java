package com.agentbridge.mcp.registry;

import com.agentbridge.scanner.model.ToolDefinition;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ToolRegistryTest {

    @Test
    void replaceAllSwapsCatalogAtomically() {
        ToolRegistry registry = new ToolRegistry();
        registry.registerAll(List.of(tool("old_a"), tool("old_b")));
        assertEquals(2, registry.size());

        registry.replaceAll(List.of(tool("new_a"), tool("new_b"), tool("new_c")));

        assertEquals(3, registry.size());
        assertEquals(List.of("new_a", "new_b", "new_c").stream().sorted().toList(),
            registry.getAllNames().stream().sorted().toList());
        assertTrue(registry.getLastRefreshed().isAfter(java.time.Instant.EPOCH));
    }

    @Test
    void replaceAllNeverExposesEmptyRegistryUnderConcurrentReads() throws Exception {
        ToolRegistry registry = new ToolRegistry();
        registry.replaceAll(List.of(tool("a"), tool("b"), tool("c")));

        AtomicBoolean sawEmpty = new AtomicBoolean(false);
        AtomicInteger reads = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(1);

        Thread reader = new Thread(() -> {
            try {
                start.await();
                for (int i = 0; i < 50_000; i++) {
                    if (registry.size() == 0) {
                        sawEmpty.set(true);
                        break;
                    }
                    reads.incrementAndGet();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                done.countDown();
            }
        });
        reader.start();
        start.countDown();

        for (int i = 0; i < 200; i++) {
            registry.replaceAll(List.of(tool("x" + i), tool("y" + i), tool("z" + i)));
        }

        done.await();
        assertFalse(sawEmpty.get(), "concurrent readers must never see size 0 during replaceAll");
        assertTrue(reads.get() > 0);
        assertEquals(3, registry.size());
    }

    private static ToolDefinition tool(String name) {
        ToolDefinition def = new ToolDefinition();
        def.setName(name);
        def.setDescription(name);
        return def;
    }
}
