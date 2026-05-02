# Session 005 — Unit Tests, Integration Test, Scripts
Date: 2026-05-02
Tool: IBM Bob (Code mode)

## Prompts Used
- Generated ToolValidatorTest.java (5 tests)
- Generated PiiRedactorTest.java (4 tests)
- Generated BackendGuardTest.java (2 tests)
- Generated SsrfGuardTest.java (3 tests)
- Generated ScannerIntegrationTest.java (2 integration tests)

## Fixes Applied
- BackendGuard changed to throw IllegalArgumentException instead of
  ForbiddenException (no JAX-RS runtime in unit test context)
- SsrfGuardTest publicUrl test changed to localhost (no DNS in test env)
- Smoke test audit check missing Authorization header — fixed

## Results
- scanner: 7 tests pass
- mcp-server: 9 tests pass
- Integration test: hits live enterprise-service, verified 8 tools parsed
- smoke-test.sh: all 8 checks green

