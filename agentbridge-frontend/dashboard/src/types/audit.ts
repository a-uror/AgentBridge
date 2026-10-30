/**
 * Type definitions for MCP audit log entries.
 * Mirrors the Java AuditEntry class (field names match Jackson serialisation).
 */

export type ErrorType = 'VALIDATION_ERROR' | 'TOOL_ERROR' | 'SYSTEM_ERROR' | 'NONE'

export type AuditStatus = 'SUCCESS' | 'TOOL_ERROR' | 'ERROR' | 'VALIDATION_ERROR' | 'BLOCKED'

export interface AuditEntry {
  requestId: string
  toolName: string
  /** Java serialises caller as both "caller" and "callerSubject" (alias getter) */
  callerSubject?: string
  caller?: string
  timestamp: string
  /** Derived boolean — Java isSuccess() getter → "SUCCESS".equals(status) */
  success: boolean
  /** Java status string: SUCCESS | TOOL_ERROR | ERROR | VALIDATION_ERROR | BLOCKED */
  status: AuditStatus
  /** Java durationMs — also aliased as executionTimeMs */
  executionTimeMs: number
  durationMs: number
  /** Java detail field — also aliased as errorMessage */
  errorMessage?: string
  detail?: string
  resultSummary?: string
  validationErrors?: string[]
  userInputRaw?: string
  flagged?: boolean
  errorType?: ErrorType
}

/** Honest audit source. Missing/unrecognised callers stay unknown — never guessed as form. */
export type AuditCaller = 'agent' | 'form' | 'unknown'

export function auditCaller(entry: Pick<AuditEntry, 'caller' | 'callerSubject'>): AuditCaller {
  const raw = (entry.callerSubject ?? entry.caller ?? '').trim().toLowerCase()
  if (raw === 'agent' || raw === 'form') return raw
  return 'unknown'
}
