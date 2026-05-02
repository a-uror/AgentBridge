package com.agentbridge.mcp;

import com.agentbridge.mcp.audit.PiiRedactor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PiiRedactorTest {

    @Test
    public void emailIsRedacted() {
        PiiRedactor redactor = new PiiRedactor();
        String input = "Contact alice@example.com for help";
        String result = redactor.redact(input);
        
        assertTrue(result.contains("[EMAIL]"));
        assertFalse(result.contains("alice@example.com"));
    }

    @Test
    public void phoneIsRedacted() {
        PiiRedactor redactor = new PiiRedactor();
        String input = "Call +254712345678 now";
        String result = redactor.redact(input);
        
        assertTrue(result.contains("[PHONE]"));
    }

    @Test
    public void nullInput_returnsNull() {
        PiiRedactor redactor = new PiiRedactor();
        String result = redactor.redact(null);
        
        assertNull(result);
    }

    @Test
    public void noSensitiveData_unchanged() {
        PiiRedactor redactor = new PiiRedactor();
        String input = "Hello world";
        String result = redactor.redact(input);
        
        assertEquals("Hello world", result);
    }
}

// Made with Bob
