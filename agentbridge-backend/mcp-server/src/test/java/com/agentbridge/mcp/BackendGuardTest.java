package com.agentbridge.mcp;

import com.agentbridge.mcp.audit.AuditLogger;
import com.agentbridge.mcp.security.BackendGuard;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
public class BackendGuardTest {

    @InjectMocks
    BackendGuard guard;

    @Mock
    AuditLogger auditLogger;

    @BeforeEach
    public void setUp() throws Exception {
        Field field = BackendGuard.class.getDeclaredField("allowedBackends");
        field.setAccessible(true);
        field.set(guard, List.of("http://localhost:8090"));
    }

    @Test
    public void allowlistedUrl_passes() {
        assertDoesNotThrow(() -> guard.validate("http://localhost:8090/orders"));
    }

    @Test
    public void nonAllowlistedUrl_throws() {
        assertThrows(IllegalArgumentException.class, () -> guard.validate("http://evil.com/hack"));
    }
}

// Made with Bob
