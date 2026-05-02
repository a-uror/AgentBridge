import { ToolsPanel } from './components/ToolsPanel'
import { ChatPanel }  from './components/ChatPanel'
import { AuditPanel } from './components/AuditPanel'

/**
 * Root application component – renders the 3-column AgentBridge dashboard.
 *
 * Layout:
 * ┌──────────────────────────────────────────────────────────────────────┐
 * │  AgentBridge Dashboard                              IBM Dev Day 2024  │  ← header
 * ├─────────────────┬───────────────────────┬───────────────────────────┤
 * │  MCP Tools  [8] │        Chat           │  Audit Log  [●Live]  [12] │
 * │  [↻ Refresh]    │                       │                           │
 * │                 │  Hello! I'm Agent…    │  cancelOrder    ✓  45ms   │
 * │  GET  listOrde… │                       │  listOrders     ✓  12ms   │
 * │  POST createOr… │  [List my orders]     │  createOrder    ✓  67ms   │
 * │  ✨NEW          │  [Cancel order 1001]  │                           │
 * │  POST cancelOr… │                       │  PII redacted             │
 * │                 │  > Cancel order 1001  │  a***@example.com         │
 * │                 │  < Order 1001 cancel… │                           │
 * └─────────────────┴───────────────────────┴───────────────────────────┘
 *
 * Column widths:
 *   Tools:  flex 1   (narrower – tool cards are compact)
 *   Chat:   flex 1.4 (wider – conversation needs more horizontal space)
 *   Audit:  flex 1   (narrower – audit entries are compact)
 */
function App() {
  return (
    <>
      {/* ── Top navigation bar ──────────────────────────────────────── */}
      <header className="app-header">
        <div className="logo">
          Agent<span>Bridge</span>
        </div>
      </header>

      {/* ── 3-column panels ─────────────────────────────────────────── */}
      <main className="panels-container">
        <ToolsPanel />
        <ChatPanel />
        <AuditPanel />
      </main>
    </>
  )
}

export default App
