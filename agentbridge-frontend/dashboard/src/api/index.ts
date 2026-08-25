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
import type { ToolListResponse, RefreshResponse, McpTool, ToolParameter, ParameterLocation } from '../types/tool'
import type { AuditEntry } from '../types/audit'
import { llmHeaders, loadLlmSettings } from '../lib/llmSettings'

// Must match MCP_SERVICE_TOKEN across services. Override with VITE_MCP_SERVICE_TOKEN.
const MCP_TOKEN = import.meta.env.VITE_MCP_SERVICE_TOKEN || 'dev-service-token'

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
  const { headers: optionHeaders, ...rest } = options
  const response = await fetch(url, {
    ...rest,
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      ...(isMcp ? { Authorization: `Bearer ${MCP_TOKEN}` } : {}),
      ...optionHeaders,
    },
  })

  if (!response.ok) {
    let message = `HTTP ${response.status} ${response.statusText}`
    try {
      const body = await response.json() as Record<string, unknown>
      // Chat failures return a structured ChatResponse with reply + error=true
      if (typeof body.reply === 'string' && body.reply.trim()) {
        message = body.reply
      } else if (typeof body.message === 'string' && body.message.trim()) {
        message = body.message
      } else if (typeof body.error === 'string' && body.error.trim()) {
        message = body.error
      }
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
 * Attaches the user-provided LLM key from sessionStorage as X-LLM-* headers.
 *
 * @param request the chat request with message and optional sessionId
 * @returns the agent's reply and metadata
 */
export async function sendChatMessage(request: ChatRequest): Promise<ChatResponse> {
  const headers = llmHeaders(loadLlmSettings())
  if (!headers['X-LLM-API-Key']) {
    throw new Error('Add your LLM API key before chatting.')
  }
  return apiFetch<ChatResponse>('/api/chat', {
    method: 'POST',
    headers,
    body: JSON.stringify(request),
  })
}

/**
 * Clears server-side LangChain4j memory for a chat session (New chat).
 */
export async function clearChatSession(sessionId: string): Promise<void> {
  await apiFetch<void>(`/api/chat/sessions/${encodeURIComponent(sessionId)}`, {
    method: 'DELETE',
  })
}

/**
 * Fetches agent-service health (process up; LLM key is supplied per chat request).
 */
export async function fetchAgentHealth(): Promise<AgentHealth | null> {
  try {
    return await apiFetch<AgentHealth>('/api/health')
  } catch {
    return null
  }
}

/**
 * Checks whether the agent-service is up and ready.
 *
 * @returns true if the service is healthy
 */
export async function checkAgentHealth(): Promise<boolean> {
  const result = await fetchAgentHealth()
  return result?.status === 'UP'
}

export interface AgentHealth {
  status: 'UP' | 'DEGRADED' | string
  service?: string
  llmMode?: string
  llmProvider?: string
  llmModel?: string
  llmBaseUrl?: string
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
  const raw = await apiFetch<Record<string, unknown>>('/mcp/tools/list', { method: 'POST' })
  return normalizeToolList(raw)
}

export async function refreshTools(): Promise<RefreshResponse> {
  const raw = await apiFetch<Record<string, unknown>>('/mcp/refresh', { method: 'POST' })
  return normalizeRefresh(raw)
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
    error?: boolean
    isError?: boolean
  }>('/mcp/tools/call', {
    method: 'POST',
    headers: { 'X-Caller': 'form' },
    body: JSON.stringify({ toolName, arguments: args }),
  })
  const text = resp.content?.[0]?.text ?? ''
  return { text, error: Boolean(resp.error ?? resp.isError) }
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
  onOpen?: () => void,
): EventSource {
  const source = new EventSource('/mcp/audit/stream')

  source.addEventListener('open', () => {
    onOpen?.()
  })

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

function asCount(value: unknown): number {
  if (typeof value === 'number') return value
  if (Array.isArray(value)) return value.length
  return 0
}

function parametersFromSchema(schema: unknown): ToolParameter[] {
  if (!schema || typeof schema !== 'object') return []
  const obj = schema as { properties?: Record<string, Record<string, unknown>>; required?: string[] }
  const properties = obj.properties
  if (!properties) return []
  const required = new Set(obj.required ?? [])
  return Object.entries(properties).map(([name, prop]) => ({
    name,
    type: typeof prop?.type === 'string' ? prop.type : 'string',
    description: typeof prop?.description === 'string' ? prop.description : undefined,
    required: required.has(name),
    location: (typeof prop?.location === 'string' ? prop.location : 'QUERY') as ParameterLocation,
    example: typeof prop?.example === 'string' ? prop.example : undefined,
  }))
}

function normalizeTool(raw: Record<string, unknown>): McpTool {
  const mapping = (raw.endpointMapping ?? {}) as Record<string, unknown>
  const parameters = Array.isArray(raw.parameters) && raw.parameters.length > 0
    ? (raw.parameters as ToolParameter[])
    : parametersFromSchema(raw.inputSchema)
  return {
    name: String(raw.name ?? ''),
    description: String(raw.description ?? ''),
    httpMethod: String(raw.httpMethod ?? mapping.method ?? ''),
    path: String(raw.path ?? mapping.path ?? ''),
    parameters,
    requiresAuth: raw.requiresAuth !== false,
    operationId: typeof raw.operationId === 'string' ? raw.operationId : String(raw.name ?? ''),
    tags: Array.isArray(raw.tags) ? (raw.tags as string[]) : undefined,
  }
}

function normalizeToolList(raw: Record<string, unknown>): ToolListResponse {
  const toolsRaw = Array.isArray(raw.tools) ? raw.tools : []
  const tools = toolsRaw
    .filter((t): t is Record<string, unknown> => !!t && typeof t === 'object')
    .map(normalizeTool)
  return {
    tools,
    count: typeof raw.count === 'number' ? raw.count : tools.length,
    lastRefreshed: typeof raw.lastRefreshed === 'string' ? raw.lastRefreshed : '',
  }
}

function normalizeRefresh(raw: Record<string, unknown>): RefreshResponse {
  return {
    status: typeof raw.status === 'string' ? raw.status : 'ok',
    totalTools: typeof raw.totalTools === 'number'
      ? raw.totalTools
      : asCount(raw.total),
    added: asCount(raw.added),
    removed: asCount(raw.removed),
    lastRefreshed: typeof raw.lastRefreshed === 'string' ? raw.lastRefreshed : '',
  }
}

