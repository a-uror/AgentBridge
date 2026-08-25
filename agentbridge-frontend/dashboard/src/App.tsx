import { ToolsPanel } from './components/ToolsPanel'
import { ChatPanel }  from './components/ChatPanel'
import { AuditPanel } from './components/AuditPanel'
import { useHealth } from './hooks/useHealth'
import { useLlmSettings } from './hooks/useLlmSettings'

/**
 * Root application component – renders the 3-column AgentBridge dashboard.
 */
function App() {
  const { state, health } = useHealth()
  const { hasKey } = useLlmSettings()

  const pillClass =
    state === 'up' ? 'health-pill health-up'
      : state === 'degraded' ? 'health-pill health-degraded'
        : state === 'down' ? 'health-pill health-down'
          : 'health-pill health-checking'

  const pillLabel =
    state === 'up' ? 'UP'
      : state === 'degraded' ? 'DEGRADED'
        : state === 'down' ? 'DOWN'
          : '…'

  const model = health?.llmModel
  const title = state === 'down'
    ? 'Agent service unreachable'
    : state === 'degraded'
      ? `Agent degraded${model ? ` · ${model}` : ''}`
      : state === 'up'
        ? hasKey
          ? `Agent healthy · API key set${model ? ` · ${model}` : ''}`
          : `Agent healthy · add API key to chat${model ? ` · default ${model}` : ''}`
        : 'Checking agent health…'

  return (
    <>
      <header className="app-header">
        <div className="logo">
          Agent<span>Bridge</span>
        </div>
        <div className="header-status" title={title}>
          <span className={pillClass}>
            <span className="health-dot" aria-hidden="true" />
            {pillLabel}
          </span>
          {state !== 'checking' && (
            <span className="header-model">
              {hasKey ? 'key set' : 'key needed'}
              {model ? ` · ${model}` : ''}
            </span>
          )}
        </div>
      </header>

      <main className="panels-container">
        <ToolsPanel />
        <ChatPanel
          defaultModel={health?.llmModel}
          defaultBaseUrl={health?.llmBaseUrl}
        />
        <AuditPanel />
      </main>
    </>
  )
}

export default App
