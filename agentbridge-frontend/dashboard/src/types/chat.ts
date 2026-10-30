/**
 * Type definitions for chat messages and API request/response shapes.
 * Mirrors the Java ChatRequest and ChatResponse classes.
 */

/** The role of a message in the conversation history. */
export type MessageRole = 'user' | 'assistant' | 'error'

/** A single message in the chat panel's conversation history. */
export interface ChatMessage {
  /** Display role: user input or assistant reply */
  role: MessageRole
  /** The text content of the message */
  content: string
  /** UTC timestamp when the message was created (ISO 8601 string) */
  timestamp: string
  /** Processing time in ms (only present on assistant messages) */
  processingTimeMs?: number
  /** MCP tools called to generate this reply (only present on assistant messages) */
  toolCallsMade?: string[]
  /** On error messages: original user text so Retry can re-send */
  retryMessage?: string
}

/** Request body for POST /api/chat */
export interface ChatRequest {
  message: string
  sessionId?: string
}

/** Response body from POST /api/chat */
export interface ChatResponse {
  reply: string
  toolCallsMade: string[]
  processingTimeMs: number
  timestamp: string
  error?: boolean
}
