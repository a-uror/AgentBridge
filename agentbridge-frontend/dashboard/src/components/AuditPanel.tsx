import { useAuditStream } from '../hooks/useAuditStream'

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
 *
 * Demo walkthrough visible in this panel:
 *   1. User sends "List my orders"         → audit entry: listOrders (success, ~45ms)
 *   2. User sends "Cancel order 1001"      → audit entry: cancelOrder (success, ~30ms)
 *   3. Rate limit test                     → audit entry: listOrders (failure, 429)
 *
 * Satisfies acceptance criteria:
 *   AC-7: "Audit shows PII-redacted, timed entries"
 */
export function AuditPanel() {
  const { entries, loading, streamStatus, error, clearEntries } = useAuditStream()

  return (
    <div className="panel">
      {/* ── Panel header ────────────────────────────────────────────── */}
      <div className="panel-header">
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
          <h2>Audit Log</h2>
          {!loading && (
            <span className="badge badge-blue">{entries.length}</span>
          )}
        </div>
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.625rem' }}>
          {/* SSE connection status dot */}
          <div className="stream-status" title={`Stream: ${streamStatus}`}>
            <div className={`stream-dot ${streamStatus}`} />
            <span>{streamStatus === 'connected' ? 'Live' : streamStatus}</span>
          </div>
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
      <div className="panel-content">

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

        {/* PII notice */}
        {entries.length > 0 && (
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

        {/* Audit entries – most recent first */}
        {entries.map((entry, i) => (
          <div
            key={entry.requestId ?? i}
            className={`audit-entry ${entry.success ? 'success' : 'failure'}`}
          >
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span className="audit-tool-name">{entry.toolName}</span>
              <span className={`badge ${entry.success ? 'badge-green' : 'badge-red'}`}>
                {entry.success ? '✓' : '✗'}
              </span>
            </div>
            <div style={{ display: 'flex', gap: '0.5rem', marginTop: '0.2rem' }}>
              <span className="audit-time">
                {new Date(entry.timestamp).toLocaleTimeString()}
              </span>
              <span className="audit-ms">{entry.executionTimeMs}ms</span>
              <span className="text-secondary" style={{ fontSize: '0.6875rem', fontFamily: 'var(--font-mono)' }}>
                {entry.callerSubject}
              </span>
            </div>
            {/* PII-redacted result summary */}
            {entry.resultSummary && (
              <div className="audit-summary">{entry.resultSummary}</div>
            )}
            {/* Error message for failed calls */}
            {!entry.success && entry.errorMessage && (
              <div className="audit-summary" style={{ color: 'var(--accent-red)' }}>
                {entry.errorMessage}
              </div>
            )}
            {/* Request ID for correlation */}
            {entry.requestId && (
              <div style={{ marginTop: '0.25rem' }}>
                <span
                  className="mono"
                  style={{ fontSize: '0.625rem', color: 'var(--text-disabled)' }}
                  title="X-Request-ID (idempotency key)"
                >
                  {entry.requestId.substring(0, 8)}…
                </span>
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  )
}
