/**
 * API client layer for dashboard.
 *
 * All requests go through the Vite dev-server proxy:
 *   /api  → http://localhost:8081 (agent-service)
 *   /mcp  → http://localhost:9080 (mcp-server)
 *
 * Functions are plain async/await — no external HTTP library needed.
 * Type-safe responses are returned directly (errors throw).
 */

import type { ChatRequest, ChatResponse } from '../types/chat'
import type { ToolListResponse, RefreshResponse } from '../types/tool'
import type { AuditEntry } from '../types/audit'

// MCP server requires a Bearer token on /mcp/*. JwtAuthFilter only checks the
// header is present and non-empty, so any non-blank token works for the demo.
const MCP_TOKEN = 'demo-service-token'

// ──────────────────────────────────────────────────────────────────────────────
// Base helpers
// ──────────────────────────────────────────────────────────────────────────────

/**
 * Shared fetch wrapper that throws on non-2xx responses.
 *
 * @param url     the request URL (relative, goes through Vite proxy)
 * @param options fetch options
 * @returns parsed JSON body
 */
async function apiFetch<T>(url: string, options: RequestInit = {}): Promise<T> {
  const isMcp = url.startsWith('/mcp')
  const response = await fetch(url, {
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      ...(isMcp ? { Authorization: `Bearer ${MCP_TOKEN}` } : {}),
      ...options.headers,
    },
    ...options,
  })

  if (!response.ok) {
    let message = `HTTP ${response.status} ${response.statusText}`
    try {
      const body = await response.json()
      message = body.error ?? body.message ?? message
    } catch {
      // ignore JSON parse failure
    }
    throw new Error(message)
  }

  // Handle 204 No Content
  if (response.status === 204) return undefined as unknown as T
  return response.json() as Promise<T>
}

// ──────────────────────────────────────────────────────────────────────────────
// Chat API (agent-service /api)
// ──────────────────────────────────────────────────────────────────────────────

/**
 * Sends a natural-language message to the AgentBridge assistant.
 *
 * @param request the chat request with message and optional sessionId
 * @returns the agent's reply and metadata
 */
export async function sendChatMessage(request: ChatRequest): Promise<ChatResponse> {
  return apiFetch<ChatResponse>('/api/chat', {
    method: 'POST',
    body: JSON.stringify(request),
  })
}

/**
 * Checks whether the agent-service is up and ready.
 *
 * @returns true if the service is healthy
 */
export async function checkAgentHealth(): Promise<boolean> {
  try {
    const result = await apiFetch<{ status: string }>('/api/health')
    return result.status === 'UP'
  } catch {
    return false
  }
}

// ──────────────────────────────────────────────────────────────────────────────
// MCP Tools API (mcp-server /mcp)
// ──────────────────────────────────────────────────────────────────────────────

/**
 * Fetches the current list of registered MCP tools.
 *
 * Calls POST /mcp/tools/list. The mcp-server caches this for 10 seconds.
 *
 * @returns tool list with count and last-refreshed timestamp
 */
export async function fetchTools(): Promise<ToolListResponse> {
  return apiFetch<ToolListResponse>('/mcp/tools/list', { method: 'POST' })
}

/**
 * Triggers a registry refresh and returns the diff.
 *
 * Calls POST /mcp/refresh. The response includes how many tools were added
 * or removed — this drives the diff-highlight animation in the Tools panel.
 *
 * @returns refresh statistics (added, removed, total)
 */
export async function refreshTools(): Promise<RefreshResponse> {
  return apiFetch<RefreshResponse>('/mcp/refresh', { method: 'POST' })
}

// ──────────────────────────────────────────────────────────────────────────────
// Direct MCP Tool Call (used by the form modal)
// ──────────────────────────────────────────────────────────────────────────────

export interface McpToolCallResult {
  text: string
  error: boolean
}

/**
 * Calls POST /mcp/tools/call directly (bypassing the AI agent).
 * Used by the form modal so users can invoke tools without typing in chat.
 * Each call is still recorded in the audit log on the mcp-server.
 */
export async function callMcpTool(
  toolName: string,
  args: Record<string, unknown>,
): Promise<McpToolCallResult> {
  const resp = await apiFetch<{
    content: Array<{ type: string; text: string }>
    error: boolean
  }>('/mcp/tools/call', {
    method: 'POST',
    body: JSON.stringify({ toolName, arguments: args }),
  })
  const text = resp.content?.[0]?.text ?? ''
  return { text, error: resp.error }
}

// ──────────────────────────────────────────────────────────────────────────────
// Audit API (mcp-server /mcp)
// ──────────────────────────────────────────────────────────────────────────────

/**
 * Fetches a snapshot of the most recent audit log entries.
 *
 * Calls GET /mcp/audit. Used to populate the Audit panel on initial load
 * before the SSE stream begins.
 *
 * @returns array of PII-redacted audit entries (most recent first)
 */
export async function fetchAuditSnapshot(): Promise<AuditEntry[]> {
  return apiFetch<AuditEntry[]>('/mcp/audit')
}

/**
 * Opens an SSE connection to the mcp-server audit stream.
 *
 * Calls GET /mcp/audit/stream. Each new tool call is broadcast as a JSON event.
 * The connection stays open until the caller closes it.
 *
 * @param onEntry called with each new AuditEntry as it arrives
 * @param onError called if the SSE connection fails
 * @returns an EventSource instance – call .close() to disconnect
 */
export function openAuditStream(
  onEntry: (entry: AuditEntry) => void,
  onError?: (error: Event) => void,
): EventSource {
  const source = new EventSource('/mcp/audit/stream')

  source.addEventListener('audit', (event: MessageEvent) => {
    try {
      const entry: AuditEntry = JSON.parse(event.data as string)
      onEntry(entry)
    } catch {
      console.error('[AuditStream] Failed to parse event:', event.data)
    }
  })

  if (onError) {
    source.addEventListener('error', onError)
  }

  return source
}
