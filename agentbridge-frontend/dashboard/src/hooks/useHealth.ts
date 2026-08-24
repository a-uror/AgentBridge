/**
 * Polls agent-service /api/health for the header status pill.
 */

import { useCallback, useEffect, useState } from 'react'
import { fetchAgentHealth, type AgentHealth } from '../api'

export type HealthState = 'checking' | 'up' | 'degraded' | 'down'

export interface UseHealthResult {
  state: HealthState
  health: AgentHealth | null
  refresh: () => Promise<void>
}

export function useHealth(pollIntervalMs = 15_000): UseHealthResult {
  const [health, setHealth] = useState<AgentHealth | null>(null)
  const [state, setState] = useState<HealthState>('checking')

  const refresh = useCallback(async () => {
    const result = await fetchAgentHealth()
    setHealth(result)
    if (!result) {
      setState('down')
    } else if (result.status === 'UP') {
      setState('up')
    } else {
      setState('degraded')
    }
  }, [])

  useEffect(() => {
    void refresh()
    if (pollIntervalMs <= 0) return
    const id = window.setInterval(() => void refresh(), pollIntervalMs)
    return () => window.clearInterval(id)
  }, [refresh, pollIntervalMs])

  return { state, health, refresh }
}
