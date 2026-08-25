import { useRef, useEffect, KeyboardEvent } from 'react'
import { clearChatSession } from '../api'
import { useChat } from '../hooks/useChat'
import { useSessionId } from '../hooks/useSessionId'
import { useLlmSettings } from '../hooks/useLlmSettings'
import { LlmKeyBanner } from './LlmKeyBanner'

interface ChatPanelProps {
  defaultModel?: string
  defaultBaseUrl?: string
}

/**
 * Chat Panel – centre column of the 3-column dashboard layout.
 *
 * Clear starts a new session (new UUID + empty UI history) so agent memory
 * cannot refer to the previous conversation.
 */
export function ChatPanel({ defaultModel, defaultBaseUrl }: ChatPanelProps) {
  const { sessionId, resetSession } = useSessionId()
  const { messages, sending, elapsedSeconds, send, retryLast, clearHistory } = useChat(sessionId)
  const { settings, hasKey, save, clear } = useLlmSettings()
  const inputRef = useRef<HTMLTextAreaElement>(null)
  const messagesEndRef = useRef<HTMLDivElement>(null)

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages, sending, elapsedSeconds])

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

  const handleClear = () => {
    const previousSession = sessionId
    clearHistory()
    resetSession()
    void clearChatSession(previousSession).catch(() => {
      // Best-effort: UI already switched to a new session id.
    })
  }

  const lastMessage = messages[messages.length - 1]
  const canRetry = !sending && lastMessage?.role === 'error' && Boolean(lastMessage.retryMessage)

  const waitingLabel = elapsedSeconds < 3
    ? 'Working…'
    : elapsedSeconds < 15
      ? `Still working… ${elapsedSeconds}s`
      : `Still waiting on the model… ${elapsedSeconds}s`

  return (
    <div className="panel" style={{ flex: '1.4' }}>
      <div className="panel-header">
        <h2>Chat</h2>
        <button
          className="btn btn-ghost"
          onClick={handleClear}
          style={{ fontSize: '0.75rem', padding: '0.25rem 0.625rem' }}
          title="Start a new conversation (resets agent memory)"
        >
          New chat
        </button>
      </div>

      <div className="panel-content">
        <div className="chat-messages">
          {messages.map((msg, i) => (
            <div key={i}>
              <div className={`chat-bubble ${msg.role}`}>
                {msg.content}
              </div>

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
                {msg.role === 'error' && i === messages.length - 1 && canRetry && (
                  <button
                    type="button"
                    className="btn btn-ghost chat-retry-btn"
                    onClick={() => void retryLast()}
                    disabled={sending}
                  >
                    Retry
                  </button>
                )}
              </div>
            </div>
          ))}

          {sending && (
            <div className="chat-bubble assistant chat-waiting">
              <div className="typing-indicator" aria-hidden="true">
                <div className="typing-dot" />
                <div className="typing-dot" />
                <div className="typing-dot" />
              </div>
              <span className="chat-waiting-label" aria-live="polite">
                {waitingLabel}
              </span>
            </div>
          )}

          <div ref={messagesEndRef} />
        </div>
      </div>

      <LlmKeyBanner
        settings={settings}
        hasKey={hasKey}
        onSave={save}
        onClear={clear}
        defaultModel={defaultModel}
        defaultBaseUrl={defaultBaseUrl}
      />

      <div className="chat-input-area">
        <textarea
          ref={inputRef}
          className="chat-input"
          placeholder={hasKey
            ? 'Enter a message… (Shift+Enter for new line)'
            : 'Add an API key above to enable chat…'}
          onKeyDown={handleKeyDown}
          disabled={sending || !hasKey}
          rows={1}
          style={{ lineHeight: 1.5 }}
        />
        <button
          className="send-btn"
          onClick={() => void handleSend()}
          disabled={sending || !hasKey}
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
