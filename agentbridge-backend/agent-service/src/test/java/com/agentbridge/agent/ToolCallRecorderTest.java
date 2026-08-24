package com.agentbridge.agent;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ToolCallRecorderTest {

    private final ToolCallRecorder recorder = new ToolCallRecorder();

    @AfterEach
    void tearDown() {
        recorder.end();
    }

    @Test
    void snapshotIsEmptyOutsideAWindow() {
        recorder.record("listOrders");
        assertThat(recorder.snapshot()).isEmpty();
    }

    @Test
    void recordsNamesInOrderWithinAWindow() {
        recorder.begin();
        recorder.record("listOrders");
        recorder.record("cancelOrder");
        assertThat(recorder.snapshot()).containsExactly("listOrders", "cancelOrder");
    }

    @Test
    void endClearsTheWindow() {
        recorder.begin();
        recorder.record("listOrders");
        recorder.end();
        assertThat(recorder.snapshot()).isEmpty();
    }
}
