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
    'Welcome to AgentBridge — a natural-language interface for your enterprise microservices.\n\n' +
    'I can help you:\n' +
    '• Query and manage orders (list, create, update, cancel)\n' +
    '• Look up customer records\n' +
    '• Refresh the tool registry when new API endpoints are deployed\n' +
    '• Explain what each MCP tool does and when it was last called\n\n' +
    'Type a request in plain English, or use the quick prompts below to get started.',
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
