package com.agentbridge.mcp;

import com.agentbridge.mcp.audit.CallerIdentity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CallerIdentityTest {

    @Test
    void agentAndFormAreKept() {
        assertEquals("agent", CallerIdentity.normalize("Agent"));
        assertEquals("form", CallerIdentity.normalize(" form "));
    }

    @Test
    void missingOrUnknownStayUnknown() {
        assertEquals("unknown", CallerIdentity.normalize(null));
        assertEquals("unknown", CallerIdentity.normalize(""));
        assertEquals("unknown", CallerIdentity.normalize("dashboard"));
    }
}
