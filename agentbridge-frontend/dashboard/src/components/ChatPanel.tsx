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
 * - "Bob is generating..." state shown when developFeature tool is in progress
 * - Tool call badges showing which MCP tools were invoked for each reply
 * - Processing time shown in the message metadata
 * - Enter to send (Shift+Enter for newline)
 * - Demo quick-prompts inline below the welcome message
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

  // Demo quick-prompt buttons (for the 2-minute hackathon demo script)
  const demoPrompts = [
    'List my orders',
    'Show pending orders',
    'Cancel order 1001',
    'Create order: 2 Widget Pros at $49.99 for Alice',
    'Add an order cancellation endpoint using IBM Bob',
  ]

  // Detect if the agent is currently running developFeature (Bob generation)
  // so we can show the specialised "Bob is building..." state.
  const isBobGenerating =
    sending &&
    messages.length > 0 &&
    messages[messages.length - 1].role === 'user' &&
    /build|add|create|generate|develop|remove|delete|fix|refactor/i.test(
      messages[messages.length - 1].content
    )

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

              {/* Quick prompts appear inline below the first welcome message */}
              {i === 0 && msg.role === 'assistant' && (
                <div style={{
                  display: 'flex',
                  flexDirection: 'column',
                  gap: '0.375rem',
                  marginTop: '0.625rem',
                  paddingLeft: '0.125rem',
                }}>
                  {demoPrompts.map(prompt => (
                    <button
                      key={prompt}
                      className="quick-prompt-btn"
                      onClick={() => {
                        if (inputRef.current) {
                          inputRef.current.value = prompt
                          inputRef.current.focus()
                        }
                      }}
                      disabled={sending}
                    >
                      <span className="quick-prompt-arrow">›</span>
                      {prompt}
                    </button>
                  ))}
                </div>
              )}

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

          {/* Specialised Bob generation state — shown when agent may be calling Bob */}
          {isBobGenerating && (
            <div className="bob-generating">
              <div className="bob-generating-header">
                <span className="bob-generating-icon">⚡</span>
                <span className="bob-generating-title">IBM Bob is generating…</span>
              </div>
              <div className="bob-generating-steps">
                <div className="bob-step bob-step-active">Analysing requirement</div>
                <div className="bob-step">Generating code</div>
                <div className="bob-step">Writing files</div>
                <div className="bob-step">Refreshing tool registry</div>
              </div>
            </div>
          )}

          {/* Standard typing indicator (non-Bob requests) */}
          {sending && !isBobGenerating && (
            <div className="chat-bubble assistant" style={{ padding: 0 }}>
              <div className="typing-indicator">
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
