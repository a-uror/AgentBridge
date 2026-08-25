/**
 * Session-scoped LLM settings (user-provided API key).
 * Kept in sessionStorage so the key clears when the tab closes.
 */

const STORAGE_KEY = 'agentbridge-llm-settings'

export interface LlmSettings {
  apiKey: string
  /** Optional OpenAI-compatible base URL override */
  baseUrl?: string
  /** Optional model id override */
  model?: string
}

export function loadLlmSettings(): LlmSettings | null {
  try {
    const raw = sessionStorage.getItem(STORAGE_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw) as Partial<LlmSettings>
    if (typeof parsed.apiKey !== 'string' || !parsed.apiKey.trim()) return null
    return {
      apiKey: parsed.apiKey.trim(),
      baseUrl: typeof parsed.baseUrl === 'string' && parsed.baseUrl.trim()
        ? parsed.baseUrl.trim()
        : undefined,
      model: typeof parsed.model === 'string' && parsed.model.trim()
        ? parsed.model.trim()
        : undefined,
    }
  } catch {
    return null
  }
}

export function saveLlmSettings(settings: LlmSettings): void {
  const next: LlmSettings = {
    apiKey: settings.apiKey.trim(),
    baseUrl: settings.baseUrl?.trim() || undefined,
    model: settings.model?.trim() || undefined,
  }
  if (!next.apiKey) {
    clearLlmSettings()
    return
  }
  sessionStorage.setItem(STORAGE_KEY, JSON.stringify(next))
}

export function clearLlmSettings(): void {
  sessionStorage.removeItem(STORAGE_KEY)
}

export function maskApiKey(apiKey: string): string {
  const trimmed = apiKey.trim()
  if (trimmed.length <= 4) return '••••'
  return `…${trimmed.slice(-4)}`
}

export function llmHeaders(settings: LlmSettings | null): Record<string, string> {
  if (!settings?.apiKey) return {}
  const headers: Record<string, string> = {
    'X-LLM-API-Key': settings.apiKey,
  }
  if (settings.baseUrl) headers['X-LLM-Base-Url'] = settings.baseUrl
  if (settings.model) headers['X-LLM-Model'] = settings.model
  return headers
}
