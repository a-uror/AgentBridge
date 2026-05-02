/**
 * Hook for managing the MCP tool list and refresh state.
 *
 * Fetches the tool list on mount and provides a refresh function that:
 * 1. Calls POST /mcp/refresh to trigger scanner re-scan
 * 2. Fetches the updated tool list
 * 3. Computes which tools were added/removed for the diff-highlight animation
 */

import { useState, useEffect, useCallback, useRef } from 'react'
import { fetchTools, refreshTools } from '../api'
import type { McpTool, RefreshResponse } from '../types/tool'

export interface UseToolsResult {
  /** Current list of registered MCP tools */
  tools: McpTool[]
  /** True while the initial load or a refresh is in progress */
  loading: boolean
  /** Error message if the last fetch failed; null otherwise */
  error: string | null
  /** Timestamp of the last successful registry refresh */
  lastRefreshed: string | null
  /** Tool names that were added in the most recent refresh (for diff highlight) */
  newlyAdded: Set<string>
  /** Tool names that were removed in the most recent refresh */
  recentlyRemoved: Set<string>
  /** Triggers a registry refresh and refetches the tool list */
  refresh: () => Promise<RefreshResponse | null>
}

/**
 * React hook that manages the MCP tools panel state.
 *
 * The diff highlight (newlyAdded / recentlyRemoved sets) drives the
 * green/red flash animation when IBM Bob's new tool appears after refresh.
 * The animation persists for 5 seconds before clearing.
 *
 * @param autoRefreshIntervalMs set to a positive number to poll automatically (0 = disabled)
 */
export function useTools(autoRefreshIntervalMs = 0): UseToolsResult {
  const [tools, setTools] = useState<McpTool[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [lastRefreshed, setLastRefreshed] = useState<string | null>(null)
  const [newlyAdded, setNewlyAdded] = useState<Set<string>>(new Set())
  const [recentlyRemoved, setRecentlyRemoved] = useState<Set<string>>(new Set())

  // Keep a stable reference to the current tool names for diff computation
  const prevToolNamesRef = useRef<Set<string>>(new Set())

  // ── Initial load ───────────────────────────────────────────────────────────
  const loadTools = useCallback(async () => {
    try {
      setLoading(true)
      setError(null)
      const result = await fetchTools()
      setTools(result.tools)
      setLastRefreshed(result.lastRefreshed)
      prevToolNamesRef.current = new Set(result.tools.map(t => t.name))
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Failed to load tools')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void loadTools()
  }, [loadTools])

  // ── Auto-refresh polling ───────────────────────────────────────────────────
  useEffect(() => {
    if (!autoRefreshIntervalMs) return
    const id = setInterval(() => { void loadTools() }, autoRefreshIntervalMs)
    return () => clearInterval(id)
  }, [autoRefreshIntervalMs, loadTools])

  // ── Manual refresh with diff computation ──────────────────────────────────
  const refresh = useCallback(async (): Promise<RefreshResponse | null> => {
    try {
      setLoading(true)
      setError(null)

      // Step 1: trigger the scanner re-scan on mcp-server
      const refreshResult = await refreshTools()

      // Step 2: fetch updated tool list
      const updated = await fetchTools()
      const updatedNames = new Set(updated.tools.map(t => t.name))
      const prevNames = prevToolNamesRef.current

      // Compute diff for animation
      const added = new Set([...updatedNames].filter(n => !prevNames.has(n)))
      const removed = new Set([...prevNames].filter(n => !updatedNames.has(n)))

      setTools(updated.tools)
      setLastRefreshed(updated.lastRefreshed)
      setNewlyAdded(added)
      setRecentlyRemoved(removed)
      prevToolNamesRef.current = updatedNames

      // Clear diff highlights after 5 seconds (long enough to be noticed in demo)
      if (added.size > 0 || removed.size > 0) {
        setTimeout(() => {
          setNewlyAdded(new Set())
          setRecentlyRemoved(new Set())
        }, 5000)
      }

      return refreshResult
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Refresh failed')
      return null
    } finally {
      setLoading(false)
    }
  }, [])

  return { tools, loading, error, lastRefreshed, newlyAdded, recentlyRemoved, refresh }
}
