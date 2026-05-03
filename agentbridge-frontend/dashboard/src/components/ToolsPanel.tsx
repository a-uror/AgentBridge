import { useState } from 'react'
import { useTools } from '../hooks/useTools'
import { FormModal, hasForm } from './FormModal'

/**
 * Tools Panel – leftmost column of the 3-column dashboard layout.
 *
 * Displays all MCP tools currently registered in the mcp-server's tool registry.
 * Each tool is shown as a card with its HTTP method, URL path, and description.
 *
 * Key features:
 * - "Refresh" button triggers POST /mcp/refresh (scanner rescan) and POST /mcp/tools/list
 * - Newly added tools flash green for 5 seconds (AC-5 diff highlight for Bob demo)
 * - Tool count badge in the header
 * - IBM Carbon HTTP method colour coding (GET=green, POST=blue, DELETE=red, etc.)
 *
 * This is the panel where the "money shot" is visible:
 * after IBM Bob generates POST /orders/{id}/cancel and the user clicks Refresh,
 * the new "cancelOrder" tool card appears with a green highlight animation.
 */
export function ToolsPanel() {
  const {
    tools,
    loading,
    error,
    lastRefreshed,
    newlyAdded,
    recentlyRemoved,
    refresh,
  } = useTools()

  const [activeFormTool, setActiveFormTool] = useState<string | null>(null)

  const handleRefresh = async () => {
    const result = await refresh()
    if (result) {
      console.info(`[ToolsPanel] Refresh: +${result.added} added, -${result.removed} removed`)
    }
  }

  return (
    <div className="panel">
      {/* ── Panel header ────────────────────────────────────────────── */}
      <div className="panel-header">
        <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
          <h2>MCP Tools</h2>
          {!loading && (
            <span className="badge badge-blue">{tools.length}</span>
          )}
        </div>
        <button
          className="btn btn-ghost"
          onClick={() => void handleRefresh()}
          disabled={loading}
          title="Re-scan enterprise-service OpenAPI and update tool registry"
          style={{ fontSize: '0.75rem', padding: '0.25rem 0.625rem' }}
        >
          {loading ? '…' : '↻ Refresh'}
        </button>
      </div>

      {/* ── Panel content ───────────────────────────────────────────── */}
      <div className="panel-content">

        {/* Last refreshed timestamp */}
        {lastRefreshed && lastRefreshed !== 'never' && (
          <div style={{ marginBottom: '0.5rem' }}>
            <span className="text-secondary" style={{ fontSize: '0.6875rem' }}>
              Last refreshed: {new Date(lastRefreshed).toLocaleTimeString()}
            </span>
          </div>
        )}

        {/* Diff summary badge – visible immediately after a refresh */}
        {(newlyAdded.size > 0 || recentlyRemoved.size > 0) && (
          <div style={{ marginBottom: '0.625rem', display: 'flex', gap: '0.375rem' }}>
            {newlyAdded.size > 0 && (
              <span className="badge badge-green">+{newlyAdded.size} new</span>
            )}
            {recentlyRemoved.size > 0 && (
              <span className="badge badge-red">-{recentlyRemoved.size} removed</span>
            )}
          </div>
        )}

        {/* Loading state */}
        {loading && (
          <p className="loading-text">Loading tools…</p>
        )}

        {/* Error state */}
        {!loading && error && (
          <p className="error-text" style={{ fontSize: '0.8125rem' }}>
            {error}
            <br />
            <span className="text-secondary" style={{ fontSize: '0.75rem' }}>
              Make sure mcp-server is running on port 9080.
            </span>
          </p>
        )}

        {/* Empty state */}
        {!loading && !error && tools.length === 0 && (
          <p className="loading-text">
            No tools registered. Click Refresh to scan enterprise-service.
          </p>
        )}

        {/* Tool cards */}
        {tools.map(tool => {
          const isNew = newlyAdded.has(tool.name)
          const isRemoved = recentlyRemoved.has(tool.name)
          return (
            <div
              key={tool.name}
              className={`tool-card ${isNew ? 'newly-added' : ''} ${isRemoved ? 'recently-removed' : ''}`}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: '0.375rem', marginBottom: '0.25rem' }}>
                <span className={`tool-method method-${tool.httpMethod}`}>
                  {tool.httpMethod}
                </span>
                <span className="tool-name">{tool.name}</span>
                <div style={{ marginLeft: 'auto', display: 'flex', gap: '0.3rem', alignItems: 'center' }}>
                  {isNew && <span className="badge badge-green">NEW</span>}
                  {hasForm(tool.name) && (
                    <button
                      className="tool-form-btn"
                      onClick={() => setActiveFormTool(tool.name)}
                      title={`Open ${tool.name} form`}
                    >
                      ⊞ Form
                    </button>
                  )}
                </div>
              </div>
              <div className="tool-path">{tool.path}</div>
              {tool.description && tool.description !== 'No description provided' && (
                <div className="tool-description">{tool.description}</div>
              )}
              {/* Parameter chips */}
              {tool.parameters && tool.parameters.length > 0 && (
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: '0.25rem', marginTop: '0.375rem' }}>
                  {tool.parameters.map(param => (
                    <span
                      key={param.name}
                      className="badge"
                      title={`${param.location} · ${param.type}${param.required ? ' · required' : ''}`}
                      style={{
                        background: 'var(--bg-primary)',
                        color: param.required ? 'var(--text-primary)' : 'var(--text-secondary)',
                        border: '1px solid var(--border)',
                        fontFamily: 'var(--font-mono)',
                      }}
                    >
                      {param.required ? '⚡' : ''}{param.name}
                    </span>
                  ))}
                </div>
              )}
            </div>
          )
        })}
      </div>

      {/* ── Form modal ──────────────────────────────────────────────── */}
      {activeFormTool && (
        <FormModal
          toolName={activeFormTool}
          onClose={() => setActiveFormTool(null)}
        />
      )}
    </div>
  )
}
