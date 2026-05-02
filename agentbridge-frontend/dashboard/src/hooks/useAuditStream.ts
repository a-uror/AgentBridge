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
import { fetchAuditSnapshot, openAuditStream } from '../api'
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

    // Step 1: load initial snapshot
    fetchAuditSnapshot()
      .then(snapshot => {
        if (!mounted) return
        setEntries(snapshot.slice(0, maxEntries))
      })
      .catch(err => {
        if (!mounted) return
        setError(err instanceof Error ? err.message : 'Failed to load audit snapshot')
      })
      .finally(() => {
        if (mounted) setLoading(false)
      })

    // Step 2: open SSE stream for real-time updates
    source = openAuditStream(
      (entry: AuditEntry) => {
        if (!mounted) return
        setEntries(prev => [entry, ...prev].slice(0, maxEntries))
        setStreamStatus('connected')
      },
      () => {
        if (!mounted) return
        // SSE error – may reconnect automatically; mark as error if persistent
        setStreamStatus('error')
        setError('Audit stream disconnected. Attempting to reconnect...')
      },
    )
    setStreamStatus('connecting')

    return () => {
      mounted = false
      source?.close()
      setStreamStatus('closed')
    }
  }, [maxEntries])

  return { entries, loading, streamStatus, error, clearEntries }
}
