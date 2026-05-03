import { useState, useEffect, useRef } from 'react'
import { useAuditStream } from '../hooks/useAuditStream'
import type { AuditEntry } from '../types/audit'

/**
 * Audit Panel – rightmost column of the 3-column dashboard layout.
 *
 * Displays a real-time stream of PII-redacted MCP tool call audit entries
 * received via SSE from GET /mcp/audit/stream on the Liberty mcp-server.
 *
 * Features:
 * - Live SSE connection with status indicator (green dot = connected)
 * - Green left-border for successful calls, red for failed calls
 * - PII-redacted result summaries (email addresses masked as a***@example.com)
 * - Execution time in milliseconds for each call
 * - "Clear" button to dismiss the in-memory list (server log is unaffected)
 * - Error filtering: show all entries or errors only
 * - Expandable validation error details
 * - Visual error indicators (red border, warning icon)
 *
 * Demo walkthrough visible in this panel:
 *   1. User sends "List my orders"         → audit entry: listOrders (success, ~45ms)
 *   2. User sends "Cancel order 1001"      → audit entry: cancelOrder (success, ~30ms)
 *   3. Rate limit test                     → audit entry: listOrders (failure, 429)
 *   4. Invalid parameters                  → audit entry: createOrder (validation error)
 *
 * Satisfies acceptance criteria:
 *   AC-7: "Audit shows PII-redacted, timed entries"
 *   AC-8: "Errors are flagged and prominently displayed"
 */
export function AuditPanel() {
  const { entries, loading, streamStatus, error, clearEntries } = useAuditStream()
  const [showErrorsOnly, setShowErrorsOnly] = useState(false)
  const [expandedEntries, setExpandedEntries] = useState<Set<string>>(new Set())
  const bottomRef = useRef<HTMLDivElement>(null)
  const contentRef = useRef<HTMLDivElement>(null)

  // Auto-scroll to the latest entry, but only when near the bottom
  useEffect(() => {
    const el = contentRef.current
    if (!el) return
    const distanceFromBottom = el.scrollHeight - el.scrollTop - el.clientHeight
    if (distanceFromBottom < 120) {
      bottomRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' })
    }
  }, [entries.length])

  const isEntrySuccess = (entry: { status?: string; success?: boolean }) =>
    entry.status === 'SUCCESS' || entry.success === true

  const filteredEntries = showErrorsOnly
    ? entries.filter(e => e.flagged || !isEntrySuccess(e))
    : entries

  const errorCount = entries.filter(e => e.flagged || !isEntrySuccess(e)).length

  const toggleExpanded = (requestId: string) => {
    setExpandedEntries(prev => {
      const next = new Set(prev)
      if (next.has(requestId)) {
        next.delete(requestId)
      } else {
        next.add(requestId)
      }
      return next
    })
  }

  return (
    <div className="panel">
      {/* ── Panel header ────────────────────────────────────────────── */}
      <div className="panel-header">
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
          <h2>Audit Log</h2>
          {!loading && (
            <>
              <span className="badge badge-blue">{entries.length}</span>
              {errorCount > 0 && (
                <span className="badge badge-red" title="Flagged errors">
                  ⚠ {errorCount}
                </span>
              )}
            </>
          )}
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.625rem' }}>
          {/* SSE connection status dot */}
          <div className="stream-status" title={`Stream: ${streamStatus}`}>
            <div className={`stream-dot ${streamStatus}`} />
            <span>{streamStatus === 'connected' ? 'Live' : streamStatus}</span>
          </div>
          {/* Error filter toggle */}
          {errorCount > 0 && (
            <button
              className={`btn ${showErrorsOnly ? 'btn-primary' : 'btn-ghost'}`}
              onClick={() => setShowErrorsOnly(!showErrorsOnly)}
              style={{ fontSize: '0.75rem', padding: '0.25rem 0.625rem' }}
              title={showErrorsOnly ? 'Show all entries' : 'Show errors only'}
            >
              {showErrorsOnly ? 'All' : 'Errors'}
            </button>
          )}
          <button
            className="btn btn-ghost"
            onClick={clearEntries}
            style={{ fontSize: '0.75rem', padding: '0.25rem 0.625rem' }}
            title="Clear audit log display (does not affect server-side log)"
          >
            Clear
          </button>
        </div>
      </div>

      {/* ── Panel content ───────────────────────────────────────────── */}
      <div className="panel-content" ref={contentRef}>

        {/* Loading initial snapshot */}
        {loading && (
          <p className="loading-text">Loading audit log…</p>
        )}

        {/* SSE error */}
        {!loading && error && (
          <p className="error-text" style={{ fontSize: '0.8125rem', marginBottom: '0.5rem' }}>
            {error}
          </p>
        )}

        {/* Empty state */}
        {!loading && entries.length === 0 && !error && (
          <p className="loading-text">
            No tool calls recorded yet. Send a chat message to see entries here.
          </p>
        )}

        {/* Filtered empty state */}
        {!loading && entries.length > 0 && filteredEntries.length === 0 && (
          <p className="loading-text">
            No errors found. All tool calls completed successfully.
          </p>
        )}

        {/* PII notice + ordering hint */}
        {filteredEntries.length > 0 && (
          <div style={{
            fontSize: '0.6875rem',
            color: 'var(--text-disabled)',
            marginBottom: '0.5rem',
            borderLeft: '2px solid var(--border)',
            paddingLeft: '0.5rem',
          }}>
            PII redacted: emails and phone numbers masked
          </div>
        )}

        {/* Audit entries – chronological (oldest first, newest at bottom) */}
        {filteredEntries.map((entry, i) => {
          const isExpanded = expandedEntries.has(entry.requestId ?? String(i))
          const hasValidationErrors = entry.validationErrors && entry.validationErrors.length > 0
          const isSuccess = entry.status === 'SUCCESS' || entry.success === true
          const errorDetail = entry.errorMessage ?? entry.detail
          const callerLabel = entry.callerSubject ?? entry.caller
          const durationLabel = entry.executionTimeMs ?? entry.durationMs
          // "form" = called from dashboard form; "agent" = called via AI chat
          const isFormCall = !callerLabel || callerLabel === 'unknown'

          return (
            <div
              key={entry.requestId ?? i}
              className={`audit-entry ${isSuccess ? 'success' : 'failure'}`}
            >
              {/* ── Row 1: tool name + status badge + result tick ── */}
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: '0.375rem', flexWrap: 'wrap' }}>
                  <span className="audit-tool-name">{entry.toolName}</span>
                  {/* Source badge */}
                  <span
                    style={{
                      fontSize: '0.6rem',
                      fontWeight: 600,
                      padding: '0.1rem 0.35rem',
                      borderRadius: '8px',
                      background: isFormCall
                        ? 'rgba(241,194,27,0.15)'
                        : 'rgba(15,98,254,0.15)',
                      color: isFormCall ? 'var(--accent-yellow)' : 'var(--accent-blue)',
                      textTransform: 'uppercase',
                      letterSpacing: '0.05em',
                    }}
                  >
                    {isFormCall ? 'form' : 'agent'}
                  </span>
                  {/* Error type badge */}
                  {!isSuccess && entry.status && entry.status !== 'SUCCESS' && (
                    <span
                      className="badge badge-red"
                      style={{ fontSize: '0.625rem', padding: '0.125rem 0.375rem' }}
                    >
                      {entry.status.replace(/_/g, ' ')}
                    </span>
                  )}
                </div>
                <span style={{ fontSize: '0.875rem', fontWeight: 700, color: isSuccess ? 'var(--accent-green)' : '#ff8389' }}>
                  {isSuccess ? '✓' : '✗'}
                </span>
              </div>

              {/* ── Row 2: time + duration + request ID ── */}
              <div style={{ display: 'flex', gap: '0.5rem', marginTop: '0.2rem', alignItems: 'center' }}>
                <span className="audit-time">
                  {new Date(entry.timestamp).toLocaleTimeString()}
                </span>
                {durationLabel !== undefined && durationLabel > 0 && (
                  <span className="audit-ms">{durationLabel}ms</span>
                )}
                {entry.requestId && (
                  <span
                    className="mono"
                    style={{ fontSize: '0.625rem', color: 'var(--text-disabled)' }}
                    title="X-Request-ID"
                  >
                    {entry.requestId.substring(0, 8)}…
                  </span>
                )}
              </div>

              {/* Error detail */}
              {!isSuccess && errorDetail && (
                <div className="audit-summary" style={{ color: '#ff8389', marginTop: '0.25rem' }}>
                  {errorDetail.length > 140 ? errorDetail.substring(0, 140) + '…' : errorDetail}
                </div>
              )}
              
              {/* Validation errors - expandable */}
              {hasValidationErrors && (
                <div style={{ marginTop: '0.5rem' }}>
                  <button
                    onClick={() => toggleExpanded(entry.requestId ?? String(i))}
                    className="btn btn-ghost"
                    style={{ 
                      fontSize: '0.6875rem', 
                      padding: '0.125rem 0.375rem',
                      color: 'var(--accent-red)'
                    }}
                  >
                    {isExpanded ? '▼' : '▶'} Validation Errors ({entry.validationErrors!.length})
                  </button>
                  
                  {isExpanded && (
                    <div style={{
                      marginTop: '0.25rem',
                      padding: '0.5rem',
                      backgroundColor: 'rgba(239, 68, 68, 0.1)',
                      borderRadius: '0.25rem',
                      fontSize: '0.75rem',
                    }}>
                      <ul style={{ margin: 0, paddingLeft: '1.25rem' }}>
                        {entry.validationErrors!.map((err, idx) => (
                          <li key={idx} style={{ color: 'var(--accent-red)', marginBottom: '0.25rem' }}>
                            {err}
                          </li>
                        ))}
                      </ul>
                      
                      {entry.userInputRaw && (
                        <div style={{ 
                          marginTop: '0.5rem', 
                          paddingTop: '0.5rem', 
                          borderTop: '1px solid var(--border)',
                          fontSize: '0.6875rem',
                          color: 'var(--text-secondary)'
                        }}>
                          <strong>User Input:</strong>
                          <div style={{ 
                            fontFamily: 'var(--font-mono)', 
                            marginTop: '0.25rem',
                            wordBreak: 'break-all'
                          }}>
                            {entry.userInputRaw}
                          </div>
                        </div>
                      )}
                    </div>
                  )}
                </div>
              )}
              
            </div>
          )
        })}

        {/* Scroll sentinel — always kept at the bottom */}
        <div ref={bottomRef} style={{ height: '1px' }} />
      </div>
    </div>
  )
}

// Made with Bob
