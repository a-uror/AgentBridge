package com.agentbridge.agent.util;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PiiRedactor utility class.
 * Verifies that PII patterns are correctly redacted.
 */
class PiiRedactorTest {

    private PiiRedactor redactor;

    @BeforeEach
    void setUp() {
        redactor = new PiiRedactor();
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Email Redaction Tests
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void testEmailRedaction() {
        String input = "Contact alice@example.com for details";
        String result = redactor.redact(input);
        assertEquals("Contact a***@example.com for details", result);
    }

    @Test
    void testMultipleEmailsRedacted() {
        String input = "Email alice@example.com or bob@test.org";
        String result = redactor.redact(input);
        assertEquals("Email a***@example.com or b***@test.org", result);
    }

    @Test
    void testEmailWithPlusSign() {
        String input = "Send to alice+spam@example.com";
        String result = redactor.redact(input);
        assertEquals("Send to a***@example.com", result);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Phone Number Redaction Tests
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void testPhoneNumberRedaction() {
        String input = "Call me at +1-555-010-1234";
        String result = redactor.redact(input);
        assertEquals("Call me at ***-***-****", result);
    }

    @Test
    void testPhoneNumberWithParentheses() {
        String input = "Phone: (555) 010-1234";
        String result = redactor.redact(input);
        assertEquals("Phone: ***-***-****", result);
    }

    @Test
    void testPhoneNumberWithDots() {
        String input = "Contact: 555.010.1234";
        String result = redactor.redact(input);
        assertEquals("Contact: ***-***-****", result);
    }

    @Test
    void testMultiplePhoneNumbers() {
        String input = "Call 555-010-1234 or 555-020-5678";
        String result = redactor.redact(input);
        assertEquals("Call ***-***-**** or ***-***-****", result);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Credit Card Redaction Tests
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void testCreditCardWithDashes() {
        String input = "Card number is 1234-5678-9012-3456";
        String result = redactor.redact(input);
        assertEquals("Card number is ****-****-****-****", result);
    }

    @Test
    void testCreditCardWithSpaces() {
        String input = "Card: 1234 5678 9012 3456";
        String result = redactor.redact(input);
        assertEquals("Card: ****-****-****-****", result);
    }

    @Test
    void testCreditCardNoSeparators() {
        String input = "Card: 1234567890123456";
        String result = redactor.redact(input);
        assertEquals("Card: ****-****-****-****", result);
    }

    @Test
    void testMultipleCreditCards() {
        String input = "Cards: 1234-5678-9012-3456 and 9876-5432-1098-7654";
        String result = redactor.redact(input);
        assertEquals("Cards: ****-****-****-**** and ****-****-****-****", result);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Combined PII Tests
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void testMultiplePiiTypes() {
        String input = "Contact alice@example.com at 555-010-1234 with card 1234-5678-9012-3456";
        String result = redactor.redact(input);
        assertEquals("Contact a***@example.com at ***-***-**** with card ****-****-****-****", result);
    }

    @Test
    void testNoPiiInMessage() {
        String input = "This is a normal message without any PII";
        String result = redactor.redact(input);
        assertEquals("This is a normal message without any PII", result);
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Edge Cases
    // ──────────────────────────────────────────────────────────────────────────

    @Test
    void testNullInput() {
        String result = redactor.redact(null);
        assertEquals("", result);
    }

    @Test
    void testEmptyInput() {
        String result = redactor.redact("");
        assertEquals("", result);
    }

    @Test
    void testBlankInput() {
        String result = redactor.redact("   ");
        assertEquals("", result);
    }

    @Test
    void testRedactAndTruncate() {
        String longMessage = "Contact alice@example.com. " + "A".repeat(200);
        String result = redactor.redactAndTruncate(longMessage, 50);
        
        assertTrue(result.length() <= 50);
        assertTrue(result.endsWith("..."));
        assertTrue(result.contains("a***@example.com"));
    }

    @Test
    void testRedactAndTruncateShortMessage() {
        String shortMessage = "Contact alice@example.com";
        String result = redactor.redactAndTruncate(shortMessage, 100);
        
        assertEquals("Contact a***@example.com", result);
        assertFalse(result.endsWith("..."));
    }
}

// Made with Bob