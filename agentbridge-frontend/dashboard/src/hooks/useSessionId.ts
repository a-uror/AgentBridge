/**
 * Hook that generates and persists a stable session ID for the current browser tab.
 *
 * The session ID is used as the @MemoryId key in the agent-service, which ties
 * all chat messages from this tab to the same LangChain4j chat memory window.
 *
 * Storage: sessionStorage (tab-scoped). Clear / "New chat" mints a fresh UUID
 * so agent memory and UI history stay aligned.
 */

import { useCallback, useState } from 'react'

const SESSION_STORAGE_KEY = 'agentbridge-session-id'

export function generateUuid(): string {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) {
    return crypto.randomUUID()
  }
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, c => {
    const r = (Math.random() * 16) | 0
    const v = c === 'x' ? r : (r & 0x3) | 0x8
    return v.toString(16)
  })
}

function readOrCreateSessionId(): string {
  try {
    const stored = sessionStorage.getItem(SESSION_STORAGE_KEY)
    if (stored) return stored
    const id = generateUuid()
    sessionStorage.setItem(SESSION_STORAGE_KEY, id)
    return id
  } catch {
    return generateUuid()
  }
}

export interface UseSessionIdResult {
  sessionId: string
  /** Mint a new session ID (new agent memory window). */
  resetSession: () => string
}

export function useSessionId(): UseSessionIdResult {
  const [sessionId, setSessionId] = useState(readOrCreateSessionId)

  const resetSession = useCallback(() => {
    const id = generateUuid()
    try {
      sessionStorage.setItem(SESSION_STORAGE_KEY, id)
    } catch {
      // privacy mode — still update in-memory id
    }
    setSessionId(id)
    return id
  }, [])

  return { sessionId, resetSession }
}
