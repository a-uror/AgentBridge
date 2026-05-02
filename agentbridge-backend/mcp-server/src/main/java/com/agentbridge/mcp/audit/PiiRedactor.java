package com.agentbridge.mcp.audit;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@ApplicationScoped
public class PiiRedactor {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}");
    private static final Pattern PHONE_PATTERN = Pattern.compile("(\\+?\\d[\\d\\s\\-]{7,}\\d)");

    public String redact(String input) {
        if (input == null) {
            return null;
        }

        String result = input;

        // Replace email addresses
        Matcher emailMatcher = EMAIL_PATTERN.matcher(result);
        result = emailMatcher.replaceAll("[EMAIL]");

        // Replace phone numbers
        Matcher phoneMatcher = PHONE_PATTERN.matcher(result);
        result = phoneMatcher.replaceAll("[PHONE]");

        return result;
    }
}

// Made with Bob
