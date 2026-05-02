/**
 * Type definitions for MCP audit log entries.
 * Mirrors the Java AuditEntry class.
 */

/** A single PII-redacted audit log entry from the mcp-server. */
export interface AuditEntry {
  /**
   * The idempotency key from the X-Request-ID header.
   * Correlates across agent-service, mcp-server, and enterprise-service logs.
   */
  requestId: string
  /** The MCP tool that was called (e.g. "cancelOrder") */
  toolName: string
  /** JWT subject of the caller (e.g. "agent-service") */
  callerSubject: string
  /** UTC timestamp (ISO 8601 string) */
  timestamp: string
  /** Whether the tool call completed successfully */
  success: boolean
  /** Elapsed time from request receipt to response (ms) */
  executionTimeMs: number
  /** PII-redacted summary of the result (emails/phones masked) */
  resultSummary: string
  /** Error message if success === false; null otherwise */
  errorMessage?: string
}
