/**
 * Hook for managing the chat panel conversation state.
 *
 * History is keyed by session ID in localStorage so a new tab / Clear
 * cannot mix UI transcripts with the wrong agent memory window.
 */

import { useState, useCallback, useRef, useEffect } from 'react'
import { sendChatMessage } from '../api'
import { loadLlmSettings } from '../lib/llmSettings'
import type { ChatMessage } from '../types/chat'

const HISTORY_PREFIX = 'agentbridge-chat-history:'
/** Legacy global key from before per-session history (migrated away on load). */
const LEGACY_HISTORY_KEY = 'agentbridge-chat-history'

export const WELCOME_MESSAGE: ChatMessage = {
  role: 'assistant',
  content:
    'Welcome to AgentBridge.\n\n' +
    'Add your OpenAI-compatible API key above the chat box (stored in this tab only).\n\n' +
    'Then ask in plain English about orders and customers.\n\n' +
    'Examples:\n' +
    '  • "Show me all orders"\n' +
    '  • "Get order 1001"\n' +
    '  • "Buy 3 laptops at $999 for Alice"\n' +
    '  • "Cancel order 1001"\n' +
    '  • "List customers"\n' +
    '  • "Refresh the tools"',
  timestamp: new Date().toISOString(),
}

function historyKey(sessionId: string): string {
  return `${HISTORY_PREFIX}${sessionId}`
}

function loadHistory(sessionId: string): ChatMessage[] {
  try {
    // Drop the old global transcript so a new tab doesn't inherit another session's UI.
    localStorage.removeItem(LEGACY_HISTORY_KEY)

    const stored = localStorage.getItem(historyKey(sessionId))
    if (stored) {
      const parsed = JSON.parse(stored) as ChatMessage[]
      if (Array.isArray(parsed) && parsed.length > 0) return parsed
    }
  } catch {
    // Ignore parse / quota errors
  }
  return [{ ...WELCOME_MESSAGE, timestamp: new Date().toISOString() }]
}

export interface UseChatResult {
  messages: ChatMessage[]
  sending: boolean
  /** Seconds elapsed while the current request is in flight (0 when idle). */
  elapsedSeconds: number
  send: (userMessage: string) => Promise<void>
  retryLast: () => Promise<void>
  /**
   * Removes persisted UI history for the current session.
   * Pair with {@code resetSession()} so agent memory resets and the welcome message reloads.
   */
  clearHistory: () => void
}

export function useChat(sessionId: string): UseChatResult {
  const [messages, setMessages] = useState<ChatMessage[]>(() => loadHistory(sessionId))
  const [sending, setSending] = useState(false)
  const [elapsedSeconds, setElapsedSeconds] = useState(0)

  const sessionIdRef = useRef(sessionId)
  sessionIdRef.current = sessionId
  const sendingRef = useRef(sending)
  sendingRef.current = sending
  const lastFailedMessageRef = useRef<string | null>(null)
  const sendStartedAtRef = useRef<number | null>(null)
  const skipNextPersistRef = useRef(false)

  // Reload transcript when the session ID changes (Clear / new chat).
  useEffect(() => {
    skipNextPersistRef.current = true
    setMessages(loadHistory(sessionId))
    lastFailedMessageRef.current = null
    setSending(false)
    setElapsedSeconds(0)
  }, [sessionId])

  useEffect(() => {
    if (skipNextPersistRef.current) {
      skipNextPersistRef.current = false
      return
    }
    try {
      localStorage.setItem(historyKey(sessionId), JSON.stringify(messages))
    } catch {
      // Ignore storage quota errors
    }
  }, [messages, sessionId])

  // Elapsed timer while waiting on the agent / LLM.
  useEffect(() => {
    if (!sending) {
      setElapsedSeconds(0)
      sendStartedAtRef.current = null
      return
    }
    sendStartedAtRef.current = Date.now()
    setElapsedSeconds(0)
    const id = window.setInterval(() => {
      const started = sendStartedAtRef.current
      if (started != null) {
        setElapsedSeconds(Math.floor((Date.now() - started) / 1000))
      }
    }, 1000)
    return () => window.clearInterval(id)
  }, [sending])

  const send = useCallback(async (userMessage: string) => {
    if (!userMessage.trim() || sendingRef.current) return

    const trimmed = userMessage.trim()
    const userMsg: ChatMessage = {
      role: 'user',
      content: trimmed,
      timestamp: new Date().toISOString(),
    }
    setMessages(prev => [...prev, userMsg])
    setSending(true)

    try {
      if (!loadLlmSettings()?.apiKey) {
        throw new Error('Add your LLM API key before chatting.')
      }

      const response = await sendChatMessage({
        message: trimmed,
        sessionId: sessionIdRef.current,
      })

      lastFailedMessageRef.current = null
      const reply = typeof response.reply === 'string' ? response.reply.trim() : ''
      setMessages(prev => [...prev, {
        role: 'assistant',
        content: reply || 'The model returned an empty reply. Try rephrasing or switch models.',
        timestamp: response.timestamp,
        processingTimeMs: response.processingTimeMs,
        toolCallsMade: response.toolCallsMade,
      }])
    } catch (err) {
      lastFailedMessageRef.current = trimmed
      const detail = err instanceof Error
        ? err.message
        : 'An unexpected error occurred. Please try again.'
      setMessages(prev => [...prev, {
        role: 'error',
        content: detail.startsWith('Error:') ? detail : `Error: ${detail}`,
        timestamp: new Date().toISOString(),
        retryMessage: trimmed,
      }])
    } finally {
      setSending(false)
    }
  }, [])

  const retryLast = useCallback(async () => {
    if (sendingRef.current) return

    let messageToRetry = lastFailedMessageRef.current
    setMessages(prev => {
      const next = [...prev]
      while (next.length > 0 && next[next.length - 1].role === 'error') {
        const err = next.pop()!
        if (!messageToRetry && err.retryMessage) {
          messageToRetry = err.retryMessage
        }
      }
      if (
        messageToRetry
        && next.length > 0
        && next[next.length - 1].role === 'user'
        && next[next.length - 1].content === messageToRetry
      ) {
        next.pop()
      }
      return next
    })

    if (!messageToRetry) return
    await Promise.resolve()
    await send(messageToRetry)
  }, [send])

  const clearHistory = useCallback(() => {
    try {
      localStorage.removeItem(historyKey(sessionIdRef.current))
    } catch {
      // ignore
    }
    lastFailedMessageRef.current = null
  }, [])

  return { messages, sending, elapsedSeconds, send, retryLast, clearHistory }
}
