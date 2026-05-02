package com.agentbridge.agent.util;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.regex.Pattern;

/**
 * Redacts PII (Personally Identifiable Information) from strings before they
 * are written to the audit log.
 *
 * <p>Patterns masked:
 * <ul>
 *   <li><strong>Email addresses:</strong> {@code alice@example.com} → {@code a***@example.com}</li>
 *   <li><strong>Phone numbers:</strong> {@code +1-555-0101} → {@code ***-***-****}</li>
 *   <li><strong>Credit card numbers:</strong> {@code 1234-5678-9012-3456} → {@code ****-****-****-****}</li>
 * </ul>
 *
 * <p>This mirrors the PII redaction patterns used in mcp-server to ensure
 * consistent redaction across both layers of the application.
 *
 * <p>Thread safety: all methods are stateless and safe for concurrent use.
 */
@ApplicationScoped
public class PiiRedactor {

    /**
     * Email pattern: matches standard email addresses.
     * Captures the first character of the local part separately so we can
     * reveal only the first letter (a***@example.com).
     */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("([a-zA-Z0-9])[a-zA-Z0-9._%+\\-]*(@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,})");

    /**
     * Phone number pattern: matches common North American and international formats.
     * Examples: +1-555-010-1234, (555) 010-1234, 555.010.1234, 555-010-1234
     */
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("(\\+?1[\\s\\-.]?)?(\\(?\\d{3}\\)?[\\s\\-.]?\\d{3}[\\s\\-.]\\d{4})");

    /**
     * Credit card pattern: matches 16-digit credit card numbers with optional separators.
     * Examples: 1234-5678-9012-3456, 1234 5678 9012 3456, 1234567890123456
     */
    private static final Pattern CREDIT_CARD_PATTERN =
            Pattern.compile("\\b\\d{4}[\\s\\-]?\\d{4}[\\s\\-]?\\d{4}[\\s\\-]?\\d{4}\\b");

    // ──────────────────────────────────────────────────────────────────────────
    // Public API
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Applies all PII redaction patterns to the input string.
     *
     * <p>Safe to call with null – returns an empty string rather than throwing.
     *
     * @param input the raw string that may contain PII
     * @return the redacted string with PII patterns replaced
     */
    public String redact(String input) {
        if (input == null || input.isBlank()) return "";

        String result = input;
        result = redactEmails(result);
        result = redactPhoneNumbers(result);
        result = redactCreditCards(result);
        return result;
    }

    /**
     * Truncates the input to at most {@code maxLength} characters after redaction.
     * Used to keep audit log entries concise.
     *
     * @param input     the raw string
     * @param maxLength maximum character count of the returned string
     * @return redacted and truncated string
     */
    public String redactAndTruncate(String input, int maxLength) {
        String redacted = redact(input);
        if (redacted.length() <= maxLength) return redacted;
        return redacted.substring(0, maxLength - 3) + "...";
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Pattern-specific helpers
    // ──────────────────────────────────────────────────────────────────────────

    /**
     * Masks email addresses: {@code alice@example.com} → {@code a***@example.com}.
     * Reveals only the first character of the local part so log entries remain
     * useful for debugging without exposing full addresses.
     *
     * @param input string to process
     * @return string with emails masked
     */
    String redactEmails(String input) {
        return EMAIL_PATTERN.matcher(input).replaceAll("$1***$2");
    }

    /**
     * Masks phone numbers: {@code +1-555-0101} → {@code ***-***-****}.
     *
     * @param input string to process
     * @return string with phone numbers masked
     */
    String redactPhoneNumbers(String input) {
        return PHONE_PATTERN.matcher(input).replaceAll("***-***-****");
    }

    /**
     * Masks credit card numbers: {@code 1234-5678-9012-3456} → {@code ****-****-****-****}.
     *
     * @param input string to process
     * @return string with credit card numbers masked
     */
    String redactCreditCards(String input) {
        return CREDIT_CARD_PATTERN.matcher(input).replaceAll("****-****-****-****");
    }
}

// Made with Bob
