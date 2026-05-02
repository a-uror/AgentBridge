import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import './styles/global.css'
import App from './App'

/**
 * React 18 entry point.
 *
 * StrictMode is enabled to surface potential issues early (double-renders
 * effects in development to detect side-effect bugs). Production builds
 * are not affected.
 */
createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
)
