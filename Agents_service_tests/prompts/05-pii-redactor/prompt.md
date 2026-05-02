# Bob Task 05 — Harden PII Redactor with Additional Patterns and Tests

## Context
The audit log must demonstrably redact PII. Bob adds credit card masking and tests
that judges can see passing. This directly addresses AC-7.

## Files to Open in Bob Before Pasting
- `agentbridge-backend/mcp-server/src/main/java/com/agentbridge/mcp/security/PiiRedactor.java`

## Bob Prompt

```
Improve PiiRedactor.java with:
1. A CREDIT_CARD_PATTERN that masks 13-16 digit card numbers (with or without spaces/hyphens): "4111-1111-1111-1111" → "****-****-****-****"
2. A PRIVATE_IP_PATTERN that replaces private IPv4 addresses (10.x, 172.16-31.x, 192.168.x) with "[IP redacted]"
3. Both patterns should be applied in the existing redact() method

Then generate a test class PiiRedactorTest at:
mcp-server/src/test/java/com/agentbridge/mcp/security/PiiRedactorTest.java

Tests:
1. redactEmails("alice@example.com") starts with "a***"
2. redactEmails("contact bob@test.org today") masks the email
3. redactPhoneNumbers("+1-555-0101") equals "***-***-****"
4. redactSsns("SSN: 123-45-6789") contains "***-**-****"
5. The credit card test: "Card: 4111-1111-1111-1111" → contains "****"
6. redact(null) returns "" without throwing NullPointerException
7. redactAndTruncate("abcdefghijklmnop", 10) returns a string of length <= 10 ending with "..."
```

## Before / After
Save files to `prompts/05-pii-redactor/before/` and `after/`
