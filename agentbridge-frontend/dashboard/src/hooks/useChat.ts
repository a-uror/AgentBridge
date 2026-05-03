/**
 * Hook for managing the chat panel conversation state.
 *
 * Handles:
 * - Conversation history (user + assistant messages)
 * - Sending messages to the agent-service POST /api/chat
 * - Loading state during model inference
 * - Error messages displayed inline
 */

import { useState, useCallback, useRef, useEffect } from 'react'
import { sendChatMessage } from '../api'
import type { ChatMessage } from '../types/chat'

const STORAGE_KEY = 'agentbridge-chat-history'

const WELCOME_MESSAGE: ChatMessage = {
  role: 'assistant',
  content:
    'Welcome to AgentBridge.\n\n' +
    'Just talk naturally — I understand synonyms and context.\n\n' +
    '  Orders\n' +
    '  • "Show me all orders" / "List orders" / "What orders do we have?"\n' +
    '  • "Show pending ones" / "Any shipped orders?"\n' +
    '  • "Get order 1001" / "Look up Wanjiku\'s order"\n' +
    '  • "Buy 3 laptops at $999 for Alice" / "Order some widgets"\n' +
    '    (I\'ll ask for anything I can\'t figure out)\n' +
    '  • "Cancel order 1001" / "Remove it" / "Drop Wanjiku\'s order"\n\n' +
    '  Customers\n' +
    '  • "Show all customers" / "List clients"\n' +
    '  • "Get customer 1"\n\n' +
    '  System\n' +
    '  • "Refresh the tools"\n\n' +
    'I\'ll resolve names, IDs and context automatically.',
  timestamp: new Date().toISOString(),
}

function loadHistory(): ChatMessage[] {
  try {
    const stored = localStorage.getItem(STORAGE_KEY)
    if (stored) {
      const parsed = JSON.parse(stored) as ChatMessage[]
      if (Array.isArray(parsed) && parsed.length > 0) return parsed
    }
  } catch {
    // Ignore parse errors — start fresh
  }
  return [WELCOME_MESSAGE]
}

export interface UseChatResult {
  /** Full conversation history (user and assistant messages) */
  messages: ChatMessage[]
  /** True while waiting for the agent-service to respond */
  sending: boolean
  /** Sends a user message and appends the assistant reply to history */
  send: (userMessage: string) => Promise<void>
  /** Clears the conversation history (does not reset server-side memory) */
  clearHistory: () => void
}

/**
 * React hook that manages the chat panel conversation.
 *
 * Each call to {@code send()} appends the user message immediately (for
 * optimistic UI), then waits for the agent-service response and appends
 * the assistant reply. Errors are surfaced as "error" role messages so
 * they appear inline in the conversation rather than as toast notifications.
 *
 * @param sessionId per-user session identifier sent to the agent-service
 *                  to associate conversation memory windows
 */
export function useChat(sessionId = 'default-session'): UseChatResult {
  const [messages, setMessages] = useState<ChatMessage[]>(loadHistory)
  const [sending, setSending] = useState(false)

  // Persist chat history to localStorage on every update
  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(messages))
    } catch {
      // Ignore storage quota errors
    }
  }, [messages])

  // Stable reference prevents stale closure in the send callback
  const sessionIdRef = useRef(sessionId)
  sessionIdRef.current = sessionId

  const send = useCallback(async (userMessage: string) => {
    if (!userMessage.trim() || sending) return

    // Append user message immediately (optimistic UI)
    const userMsg: ChatMessage = {
      role: 'user',
      content: userMessage.trim(),
      timestamp: new Date().toISOString(),
    }
    setMessages(prev => [...prev, userMsg])
    setSending(true)

    try {
      const response = await sendChatMessage({
        message: userMessage.trim(),
        sessionId: sessionIdRef.current,
      })

      const assistantMsg: ChatMessage = {
        role: 'assistant',
        content: response.reply,
        timestamp: response.timestamp,
        processingTimeMs: response.processingTimeMs,
        toolCallsMade: response.toolCallsMade,
      }
      setMessages(prev => [...prev, assistantMsg])

    } catch (err) {
      const errorMsg: ChatMessage = {
        role: 'error',
        content: err instanceof Error
          ? `Error: ${err.message}`
          : 'An unexpected error occurred. Please try again.',
        timestamp: new Date().toISOString(),
      }
      setMessages(prev => [...prev, errorMsg])
    } finally {
      setSending(false)
    }
  }, [sending])

  const clearHistory = useCallback(() => {
    localStorage.removeItem(STORAGE_KEY)
    setMessages([{ ...WELCOME_MESSAGE, timestamp: new Date().toISOString() }])
  }, [])

  return { messages, sending, send, clearHistory }
}
