/**
 * Hook that connects to the mcp-server SSE audit stream and maintains
 * the in-memory list of PII-redacted audit entries.
 *
 * On mount:
 *   1. Fetches history once via GET /mcp/audit
 *   2. Opens an SSE connection to GET /mcp/audit/stream (live events only)
 *   3. Deduplicates by requestId so EventSource reconnects do not double entries
 *
 * On unmount: closes the SSE connection to prevent memory leaks.
 */

import { useState, useEffect, useCallback } from 'react'
import { fetchAuditSnapshot, openAuditStream } from '../api'
import type { AuditEntry } from '../types/audit'

export interface UseAuditStreamResult {
  /** Audit entries, chronological (oldest first, capped at maxEntries) */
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

function entryKey(entry: AuditEntry, fallback: string): string {
  return entry.requestId || fallback
}

function mergeEntry(prev: AuditEntry[], entry: AuditEntry, maxEntries: number): AuditEntry[] {
  const key = entryKey(entry, '')
  if (key && prev.some(e => entryKey(e, '') === key)) {
    return prev
  }
  return [...prev, entry].slice(-maxEntries)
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

    const load = async () => {
      try {
        const snapshot = await fetchAuditSnapshot()
        if (!mounted) return
        const seen = new Set<string>()
        const unique: AuditEntry[] = []
        for (const entry of snapshot) {
          const key = entryKey(entry, `${entry.timestamp}-${entry.toolName}-${unique.length}`)
          if (seen.has(key)) continue
          seen.add(key)
          unique.push(entry)
        }
        setEntries(unique.slice(-maxEntries))
        setError(null)
      } catch (err) {
        if (!mounted) return
        setError(err instanceof Error ? err.message : 'Failed to load audit history')
      } finally {
        if (mounted) setLoading(false)
      }

      if (!mounted) return

      source = openAuditStream(
        (entry: AuditEntry) => {
          if (!mounted) return
          setEntries(prev => mergeEntry(prev, entry, maxEntries))
        },
        () => {
          if (!mounted) return
          setStreamStatus('error')
          setError(prev => prev ?? 'Audit stream disconnected. Attempting to reconnect...')
        },
        () => {
          if (!mounted) return
          setStreamStatus('connected')
          setError(null)
        },
      )
      if (!mounted) {
        source.close()
        source = null
      }
    }

    void load()

    return () => {
      mounted = false
      source?.close()
      setStreamStatus('closed')
    }
  }, [maxEntries])

  return { entries, loading, streamStatus, error, clearEntries }
}
