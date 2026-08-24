/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_MCP_SERVICE_TOKEN?: string
}

interface ImportMeta {
  readonly env: ImportMetaEnv
}
