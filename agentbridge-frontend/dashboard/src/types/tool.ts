/**
 * Type definitions for MCP tool definitions and registry responses.
 * Mirrors the Java McpToolDefinition and McpToolParameter classes.
 */

/** Where a parameter appears in the HTTP request to enterprise-service. */
export type ParameterLocation = 'PATH' | 'QUERY' | 'BODY' | 'HEADER'

/** A single parameter accepted by an MCP tool. */
export interface ToolParameter {
  /** Parameter name, e.g. "id", "status", "product" */
  name: string
  /** JSON Schema type: "string" | "integer" | "number" | "boolean" | "object" */
  type: string
  /** Human-readable description from the OpenAPI spec */
  description?: string
  /** Whether this parameter must be provided in every call */
  required: boolean
  /** Where the parameter appears in the outgoing HTTP request */
  location: ParameterLocation
  /** Example value for tooltip display */
  example?: string
}

/** One MCP tool, as returned by POST /mcp/tools/list */
export interface McpTool {
  /** camelCase tool name, e.g. "listOrders", "cancelOrder" */
  name: string
  /** Human-readable description used by LangChain4j for tool selection */
  description: string
  /** HTTP method: GET | POST | PUT | DELETE | PATCH */
  httpMethod: string
  /** URL path template, e.g. "/orders/{id}/cancel" */
  path: string
  /** Ordered list of parameters. May be omitted for tools with no params. */
  parameters?: ToolParameter[]
  /** Whether the enterprise endpoint requires auth */
  requiresAuth: boolean
  /** OpenAPI operationId if available */
  operationId?: string
  /** OpenAPI tags (e.g. ["Orders"]) */
  tags?: string[]
}

/** Response from POST /mcp/tools/list */
export interface ToolListResponse {
  tools: McpTool[]
  count: number
  lastRefreshed: string
}

/** Response from POST /mcp/refresh */
export interface RefreshResponse {
  status: string
  totalTools: number
  added: number
  removed: number
  lastRefreshed: string
}
