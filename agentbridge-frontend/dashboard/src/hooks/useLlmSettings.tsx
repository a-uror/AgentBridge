/**
 * Shared session LLM settings so header + chat panel stay in sync.
 */

import {
  createContext,
  useCallback,
  useContext,
  useMemo,
  useState,
  type ReactNode,
} from 'react'
import {
  clearLlmSettings,
  loadLlmSettings,
  saveLlmSettings,
  type LlmSettings,
} from '../lib/llmSettings'

export interface LlmSettingsContextValue {
  settings: LlmSettings | null
  hasKey: boolean
  save: (settings: LlmSettings) => void
  clear: () => void
}

const LlmSettingsContext = createContext<LlmSettingsContextValue | null>(null)

export function LlmSettingsProvider({ children }: { children: ReactNode }) {
  const [settings, setSettings] = useState<LlmSettings | null>(() => loadLlmSettings())

  const save = useCallback((next: LlmSettings) => {
    saveLlmSettings(next)
    setSettings(loadLlmSettings())
  }, [])

  const clear = useCallback(() => {
    clearLlmSettings()
    setSettings(null)
  }, [])

  const value = useMemo(
    () => ({
      settings,
      hasKey: Boolean(settings?.apiKey),
      save,
      clear,
    }),
    [settings, save, clear],
  )

  return (
    <LlmSettingsContext.Provider value={value}>
      {children}
    </LlmSettingsContext.Provider>
  )
}

export function useLlmSettings(): LlmSettingsContextValue {
  const ctx = useContext(LlmSettingsContext)
  if (!ctx) {
    throw new Error('useLlmSettings must be used within LlmSettingsProvider')
  }
  return ctx
}
