/**
 * Hook that generates and persists a stable session ID for the current browser tab.
 *
 * The session ID is used as the @MemoryId key in the agent-service, which ties
 * all chat messages from this tab to the same LangChain4j chat memory window.
 * This enables natural follow-up questions like "Cancel that one" to reference
 * the orders the agent listed in the same conversation.
 *
 * Storage: sessionStorage (tab-scoped, cleared when the tab is closed).
 * This means each new tab gets its own conversation history, but refreshing
 * the page within the same tab preserves the agent's memory context.
 */

import { useMemo } from 'react'

const SESSION_STORAGE_KEY = 'agentbridge-session-id'

function generateUuid(): string {
  // crypto.randomUUID() is available in all modern browsers + Node 14.17+
  if (typeof crypto !== 'undefined' && crypto.randomUUID) {
    return crypto.randomUUID()
  }
  // Fallback for older environments
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, c => {
    const r = (Math.random() * 16) | 0
    const v = c === 'x' ? r : (r & 0x3) | 0x8
    return v.toString(16)
  })
}

/**
 * Returns a stable UUID session identifier for the current browser tab.
 *
 * The ID is created once per tab session and reused on page refresh so the
 * agent-service memory window survives navigation within the same tab.
 *
 * @returns a UUID string, e.g. "a3f1b2c4-d5e6-4f70-8192-abcdef012345"
 */
export function useSessionId(): string {
  return useMemo(() => {
    try {
      const stored = sessionStorage.getItem(SESSION_STORAGE_KEY)
      if (stored) return stored
      const id = generateUuid()
      sessionStorage.setItem(SESSION_STORAGE_KEY, id)
      return id
    } catch {
      // sessionStorage may be blocked in some privacy modes — generate ephemeral ID
      return generateUuid()
    }
  }, [])
}
