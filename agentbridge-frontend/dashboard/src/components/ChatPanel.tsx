import { useRef, useEffect, KeyboardEvent } from 'react'
import { useChat } from '../hooks/useChat'
import { useSessionId } from '../hooks/useSessionId'

/**
 * Chat Panel – centre column of the 3-column dashboard layout.
 *
 * Provides the natural-language interface to the AgentBridge AI agent.
 * Users type messages and the agent responds by calling MCP tools and
 * formatting the results into human-readable replies.
 *
 * Features:
 * - Per-tab session ID wired to agent-service memory window (follow-up questions work)
 * - Tool call badges showing which MCP tools were invoked for each reply
 * - Processing time shown in the message metadata
 * - Enter to send (Shift+Enter for newline)
 */
export function ChatPanel() {
  const sessionId = useSessionId()
  const { messages, sending, send, clearHistory } = useChat(sessionId)
  const inputRef = useRef<HTMLTextAreaElement>(null)
  const messagesEndRef = useRef<HTMLDivElement>(null)

  // Auto-scroll to bottom when new messages arrive
  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages, sending])

  // Handle Enter key (send) vs Shift+Enter (newline)
  const handleKeyDown = (e: KeyboardEvent<HTMLTextAreaElement>) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      void handleSend()
    }
  }

  const handleSend = async () => {
    const text = inputRef.current?.value.trim()
    if (!text || sending) return
    if (inputRef.current) inputRef.current.value = ''
    await send(text)
  }

  return (
    <div className="panel" style={{ flex: '1.4' }}>
      {/* ── Panel header ────────────────────────────────────────────── */}
      <div className="panel-header">
        <h2>Chat</h2>
        <button
          className="btn btn-ghost"
          onClick={clearHistory}
          style={{ fontSize: '0.75rem', padding: '0.25rem 0.625rem' }}
          title="Clear conversation history"
        >
          Clear
        </button>
      </div>

      {/* ── Messages ────────────────────────────────────────────────── */}
      <div className="panel-content">
        <div className="chat-messages">
          {messages.map((msg, i) => (
            <div key={i}>
              <div className={`chat-bubble ${msg.role}`}>
                {msg.content}
              </div>

              {/* Message metadata: time + processing time + tool call badges */}
              <div className="chat-meta" style={{
                justifyContent: msg.role === 'user' ? 'flex-end' : 'flex-start',
              }}>
                <span>{new Date(msg.timestamp).toLocaleTimeString()}</span>
                {msg.processingTimeMs !== undefined && (
                  <span>{msg.processingTimeMs}ms</span>
                )}
                {msg.toolCallsMade && msg.toolCallsMade.length > 0 && (
                  <span style={{ display: 'flex', gap: '0.25rem', flexWrap: 'wrap' }}>
                    {msg.toolCallsMade.map(tool => (
                      <span key={tool} className="tool-badge">⚙ {tool}</span>
                    ))}
                  </span>
                )}
              </div>
            </div>
          ))}

          {sending && (
            <div className="chat-bubble assistant" style={{ padding: 0 }}>
              <div className="typing-indicator" aria-label="Agent is working">
                <div className="typing-dot" />
                <div className="typing-dot" />
                <div className="typing-dot" />
              </div>
            </div>
          )}

          <div ref={messagesEndRef} />
        </div>
      </div>

      {/* ── Input area ──────────────────────────────────────────────── */}
      <div className="chat-input-area">
        <textarea
          ref={inputRef}
          className="chat-input"
          placeholder="Enter a message… (Shift+Enter for new line)"
          onKeyDown={handleKeyDown}
          disabled={sending}
          rows={1}
          style={{ lineHeight: 1.5 }}
        />
        <button
          className="send-btn"
          onClick={() => void handleSend()}
          disabled={sending}
          aria-label="Send message"
        >
          {sending ? (
            <span className="send-spinner">
              <span /><span /><span />
            </span>
          ) : (
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.5" strokeLinecap="round" strokeLinejoin="round">
              <line x1="22" y1="2" x2="11" y2="13" />
              <polygon points="22 2 15 22 11 13 2 9 22 2" />
            </svg>
          )}
        </button>
      </div>
    </div>
  )
}
