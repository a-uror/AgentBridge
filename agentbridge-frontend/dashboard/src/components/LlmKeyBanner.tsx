import { FormEvent, useState } from 'react'
import { maskApiKey, type LlmSettings } from '../lib/llmSettings'

interface LlmKeyBannerProps {
  settings: LlmSettings | null
  hasKey: boolean
  onSave: (settings: LlmSettings) => void
  onClear: () => void
  defaultModel?: string
  defaultBaseUrl?: string
}

/**
 * Compact gate above the chat input: paste an OpenAI-compatible API key.
 * Key lives in sessionStorage only (cleared when the tab closes).
 */
export function LlmKeyBanner({
  settings,
  hasKey,
  onSave,
  onClear,
  defaultModel,
  defaultBaseUrl,
}: LlmKeyBannerProps) {
  const [editing, setEditing] = useState(!hasKey)
  const [apiKey, setApiKey] = useState('')
  const [baseUrl, setBaseUrl] = useState(settings?.baseUrl ?? '')
  const [model, setModel] = useState(settings?.model ?? '')
  const [showAdvanced, setShowAdvanced] = useState(
    Boolean(settings?.baseUrl || settings?.model),
  )
  const [error, setError] = useState<string | null>(null)

  const openEditor = () => {
    setApiKey('')
    setBaseUrl(settings?.baseUrl ?? '')
    setModel(settings?.model ?? '')
    setShowAdvanced(Boolean(settings?.baseUrl || settings?.model))
    setError(null)
    setEditing(true)
  }

  const handleSubmit = (e: FormEvent) => {
    e.preventDefault()
    if (!apiKey.trim()) {
      setError('API key is required')
      return
    }
    onSave({
      apiKey: apiKey.trim(),
      baseUrl: baseUrl.trim() || undefined,
      model: model.trim() || undefined,
    })
    setApiKey('')
    setError(null)
    setEditing(false)
  }

  if (hasKey && !editing) {
    return (
      <div className="llm-key-banner llm-key-ready">
        <div className="llm-key-summary">
          <span className="llm-key-status" title="Stored in this browser tab only">
            API key {maskApiKey(settings!.apiKey)}
          </span>
          {(settings?.model || defaultModel) && (
            <span className="llm-key-meta mono">
              {settings?.model ?? defaultModel}
            </span>
          )}
        </div>
        <div className="llm-key-actions">
          <button type="button" className="btn btn-ghost" onClick={openEditor}>
            Change
          </button>
          <button type="button" className="btn btn-ghost" onClick={onClear}>
            Clear
          </button>
        </div>
      </div>
    )
  }

  return (
    <form className="llm-key-banner llm-key-form" onSubmit={handleSubmit}>
      <p className="llm-key-hint">
        Paste your OpenAI-compatible API key to chat. It stays in this tab only
        (sessionStorage) and is sent as <code>X-LLM-API-Key</code>.
      </p>
      <div className="llm-key-row">
        <input
          type="password"
          className="form-input llm-key-input"
          autoComplete="off"
          spellCheck={false}
          placeholder="API key"
          value={apiKey}
          onChange={(e) => {
            setApiKey(e.target.value)
            if (error) setError(null)
          }}
          aria-label="LLM API key"
        />
        <button type="submit" className="btn btn-primary llm-key-save">
          Save
        </button>
      </div>
      {error && <p className="llm-key-error">{error}</p>}
      <button
        type="button"
        className="btn btn-ghost llm-key-advanced-toggle"
        onClick={() => setShowAdvanced((v) => !v)}
      >
        {showAdvanced ? 'Hide provider options' : 'Provider options'}
      </button>
      {showAdvanced && (
        <div className="llm-key-advanced">
          <label className="form-group">
            <span className="form-label">Base URL</span>
            <input
              type="url"
              className="form-input"
              placeholder={defaultBaseUrl ?? 'https://api.openai.com/v1/'}
              value={baseUrl}
              onChange={(e) => setBaseUrl(e.target.value)}
            />
          </label>
          <label className="form-group">
            <span className="form-label">Model</span>
            <input
              type="text"
              className="form-input"
              placeholder={defaultModel ?? 'gpt-4o-mini'}
              value={model}
              onChange={(e) => setModel(e.target.value)}
            />
          </label>
        </div>
      )}
      {hasKey && (
        <button
          type="button"
          className="btn btn-ghost"
          onClick={() => {
            setEditing(false)
            setError(null)
          }}
        >
          Cancel
        </button>
      )}
    </form>
  )
}
