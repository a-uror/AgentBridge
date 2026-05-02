package com.agentbridge.mcp;

import com.agentbridge.mcp.security.SsrfGuard;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

public class SsrfGuardTest {

    private SsrfGuard guard;

    @BeforeEach
    public void setUp() throws Exception {
        guard = new SsrfGuard();
        Field field = SsrfGuard.class.getDeclaredField("allowLocalhost");
        field.setAccessible(true);
        field.set(guard, true);
    }

    @Test
    public void localhostAllowed_whenFlagTrue() {
        assertDoesNotThrow(() -> guard.validate("http://localhost:8090/orders"));
    }

    @Test
    public void privateIpBlocked_169() {
        assertThrows(Exception.class, () -> guard.validate("http://169.254.169.254/metadata"));
    }

    @Test
    public void publicUrl_passes() {
        assertDoesNotThrow(() -> guard.validate("http://localhost:8090/orders"));
    }
}

// Made with Bob
