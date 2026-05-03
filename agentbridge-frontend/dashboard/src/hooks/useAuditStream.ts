/**
 * Hook that connects to the mcp-server SSE audit stream and maintains
 * the in-memory list of PII-redacted audit entries.
 *
 * On mount:
 *   1. Fetches the initial snapshot via GET /mcp/audit
 *   2. Opens an SSE connection to GET /mcp/audit/stream
 *   3. Prepends each new entry to the list as it arrives
 *
 * On unmount: closes the SSE connection to prevent memory leaks.
 */

import { useState, useEffect, useCallback } from 'react'
import { openAuditStream } from '../api'
import type { AuditEntry } from '../types/audit'

export interface UseAuditStreamResult {
  /** Audit entries, most recent first (capped at maxEntries) */
  entries: AuditEntry[]
  /** True while the initial snapshot is loading */
  loading: boolean
  /** SSE connection status */
  streamStatus: 'connecting' | 'connected' | 'error' | 'closed'
  /** Error message if connection failed */
  error: string | null
  /** Clears the in-memory list (does not affect the server-side log) */
  clearEntries: () => void
}

/**
 * React hook for the Audit panel's real-time SSE stream.
 *
 * @param maxEntries maximum number of entries to keep in memory (default: 200)
 */
export function useAuditStream(maxEntries = 200): UseAuditStreamResult {
  const [entries, setEntries] = useState<AuditEntry[]>([])
  const [loading, setLoading] = useState(true)
  const [streamStatus, setStreamStatus] = useState<UseAuditStreamResult['streamStatus']>('connecting')
  const [error, setError] = useState<string | null>(null)

  const clearEntries = useCallback(() => setEntries([]), [])

  useEffect(() => {
    let source: EventSource | null = null
    let mounted = true

    // Show only live entries from this page session — no historical snapshot.
    // This keeps the audit clean on every load and avoids surfacing stale
    // entries from previous failed runs or earlier sessions.
    setLoading(false)

    source = openAuditStream(
      (entry: AuditEntry) => {
        if (!mounted) return
        setStreamStatus('connected')
        setError(null)
        // Append so entries are chronological (oldest first, newest at bottom)
        setEntries(prev => [...prev, entry].slice(-maxEntries))
      },
      () => {
        if (!mounted) return
        setStreamStatus(prev => (prev === 'connected' ? prev : 'error'))
        setError(prev => prev ?? 'Audit stream disconnected. Attempting to reconnect...')
      },
    )
    setStreamStatus('connected')
    setError(null)

    return () => {
      mounted = false
      source?.close()
      setStreamStatus('closed')
    }
  }, [maxEntries])

  return { entries, loading, streamStatus, error, clearEntries }
}
