import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './styles/global.css'
import App from './App'
import { LlmSettingsProvider } from './hooks/useLlmSettings'

/**
 * React 18 entry point.
 *
 * StrictMode is enabled to surface potential issues early (double-renders
 * effects in development to detect side-effect bugs). Production builds
 * are not affected.
 */
createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <LlmSettingsProvider>
      <App />
    </LlmSettingsProvider>
  </StrictMode>,
)
