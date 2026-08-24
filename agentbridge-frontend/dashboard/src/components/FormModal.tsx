import { useState, useEffect, FormEvent } from 'react'
import { callMcpTool } from '../api'

// ── Form field & config types ─────────────────────────────────────────────────

type FieldDef = {
  name: string
  label: string
  type: 'text' | 'number' | 'email'
  placeholder: string
  required: boolean
}

type FormConfig = {
  title: string
  subtitle: string
  submitLabel: string
  danger?: boolean
  fields: FieldDef[]
}

// ── Form configurations for each MCP tool ────────────────────────────────────

const FORM_CONFIGS: Record<string, FormConfig> = {
  createOrder: {
    title: 'Create Order',
    subtitle: 'Place a new order in the enterprise system',
    submitLabel: 'Create Order',
    fields: [
      { name: 'customerName', label: 'Customer Name', type: 'text',   placeholder: 'e.g. Wanjiku Kamau',          required: true  },
      { name: 'item',         label: 'Item / Product', type: 'text',   placeholder: 'e.g. Dell Latitude Laptop',   required: true  },
      { name: 'quantity',     label: 'Quantity',        type: 'number', placeholder: '1',                           required: true  },
      { name: 'price',        label: 'Unit Price (USD)',type: 'number', placeholder: '999.00',                      required: true  },
    ],
  },
  createCustomer: {
    title: 'Create Customer',
    subtitle: 'Register a new customer account',
    submitLabel: 'Create Customer',
    fields: [
      { name: 'name',  label: 'Full Name',      type: 'text',  placeholder: 'e.g. Jane Mwangi',      required: true },
      { name: 'email', label: 'Email Address',   type: 'email', placeholder: 'jane@company.com',      required: true },
    ],
  },
  updateCustomer: {
    title: 'Update Customer',
    subtitle: "Edit an existing customer's name or email",
    submitLabel: 'Save Changes',
    fields: [
      { name: 'id',    label: 'Customer ID',    type: 'number', placeholder: '1',                    required: true },
      { name: 'name',  label: 'Full Name',      type: 'text',   placeholder: 'e.g. Jane Mwangi',     required: true },
      { name: 'email', label: 'Email Address',  type: 'email',  placeholder: 'jane@company.com',     required: true },
    ],
  },
  cancelOrder: {
    title: 'Cancel Order',
    subtitle: "Set an order's status to CANCELLED",
    submitLabel: 'Cancel Order',
    danger: true,
    fields: [
      { name: 'id', label: 'Order ID', type: 'number', placeholder: '1001', required: true },
    ],
  },
  getOrder: {
    title: 'Get Order',
    subtitle: 'Look up a single order by its ID',
    submitLabel: 'Fetch Order',
    fields: [
      { name: 'id', label: 'Order ID', type: 'number', placeholder: '1001', required: true },
    ],
  },
  getCustomer: {
    title: 'Get Customer',
    subtitle: 'Look up a single customer by their ID',
    submitLabel: 'Fetch Customer',
    fields: [
      { name: 'id', label: 'Customer ID', type: 'number', placeholder: '1', required: true },
    ],
  },
  deleteCustomer: {
    title: 'Delete Customer',
    subtitle: 'Permanently remove a customer and all their orders',
    submitLabel: 'Delete Customer',
    danger: true,
    fields: [
      { name: 'id', label: 'Customer ID', type: 'number', placeholder: '1', required: true },
    ],
  },
  listOrders: {
    title: 'List All Orders',
    subtitle: 'Retrieve every order in the system',
    submitLabel: 'Fetch Orders',
    fields: [],
  },
  listOrdersByStatus: {
    title: 'List Orders by Status',
    subtitle: 'Filter orders by lifecycle status',
    submitLabel: 'Fetch Orders',
    fields: [
      { name: 'status', label: 'Status', type: 'text', placeholder: 'NEW, PROCESSING, SHIPPED, or CANCELLED', required: true },
    ],
  },
  listCustomers: {
    title: 'List All Customers',
    subtitle: 'Retrieve every customer in the system',
    submitLabel: 'Fetch Customers',
    fields: [],
  },
}

export function hasForm(toolName: string): boolean {
  return toolName in FORM_CONFIGS
}

// ── Main component ────────────────────────────────────────────────────────────

interface FormModalProps {
  toolName: string
  onClose: () => void
}

export function FormModal({ toolName, onClose }: FormModalProps) {
  const config = FORM_CONFIGS[toolName]
  const [values, setValues] = useState<Record<string, string>>({})
  const [submitting, setSubmitting] = useState(false)
  const [result, setResult] = useState<{ text: string; error: boolean } | null>(null)

  useEffect(() => {
    const handler = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose()
    }
    document.addEventListener('keydown', handler)
    return () => document.removeEventListener('keydown', handler)
  }, [onClose])

  if (!config) return null

  const handleChange = (name: string, value: string) => {
    setValues(prev => ({ ...prev, [name]: value }))
  }

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault()
    setSubmitting(true)
    setResult(null)

    const args: Record<string, unknown> = {}
    for (const field of config.fields) {
      const val = values[field.name] ?? ''
      args[field.name] = field.type === 'number' ? Number(val) : val
    }

    try {
      const res = await callMcpTool(toolName, args)
      setResult(res)
    } catch (err) {
      setResult({
        text: err instanceof Error ? err.message : 'Request failed',
        error: true,
      })
    } finally {
      setSubmitting(false)
    }
  }

  const handleReset = () => {
    setResult(null)
    setValues({})
  }

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-panel" onClick={e => e.stopPropagation()}>

        {/* ── Header ──────────────────────────────────────────────────── */}
        <div className="modal-header">
          <div>
            <h3 className="modal-title">{config.title}</h3>
            <p className="modal-subtitle">{config.subtitle}</p>
          </div>
          <button className="modal-close" onClick={onClose} title="Close (Esc)">✕</button>
        </div>

        {/* ── Body ────────────────────────────────────────────────────── */}
        <div className="modal-body">
          {result === null ? (
            <form onSubmit={handleSubmit}>
              {config.fields.length === 0 ? (
                <p style={{ color: 'var(--text-secondary)', fontSize: '0.875rem', marginBottom: '0.5rem' }}>
                  No parameters required. Click the button below to run.
                </p>
              ) : (
                <div className="form-fields">
                  {config.fields.map(field => (
                    <div key={field.name} className="form-group">
                      <label className="form-label" htmlFor={`field-${field.name}`}>
                        {field.label}
                        {field.required && <span className="form-required">*</span>}
                      </label>
                      <input
                        id={`field-${field.name}`}
                        className="form-input"
                        type={field.type}
                        placeholder={field.placeholder}
                        value={values[field.name] ?? ''}
                        onChange={e => handleChange(field.name, e.target.value)}
                        required={field.required}
                        min={field.type === 'number' ? 0 : undefined}
                        step={field.type === 'number' ? 'any' : undefined}
                        autoComplete="off"
                      />
                    </div>
                  ))}
                </div>
              )}

              <div className="modal-footer">
                <button type="button" className="btn btn-ghost" onClick={onClose}>
                  Cancel
                </button>
                <button
                  type="submit"
                  className={`btn ${config.danger ? 'btn-danger' : 'btn-primary'}`}
                  disabled={submitting}
                >
                  {submitting ? (
                    <span style={{ display: 'flex', alignItems: 'center', gap: '0.375rem' }}>
                      <span className="send-spinner"><span /><span /><span /></span>
                      Submitting…
                    </span>
                  ) : config.submitLabel}
                </button>
              </div>
            </form>
          ) : (
            <div>
              <ResultDisplay text={result.text} error={result.error} />
              <div className="modal-footer">
                <button className="btn btn-ghost" onClick={handleReset}>← New Request</button>
                <button className="btn btn-ghost" onClick={onClose}>Close</button>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  )
}

// ── Result display ────────────────────────────────────────────────────────────

function ResultDisplay({ text, error }: { text: string; error: boolean }) {
  if (error) {
    let message = text
    // Try to extract a clean message from the MCP error format
    const match = text.match(/"details"\s*:\s*"([^"]+)"/)
    if (match) message = match[1]
    return (
      <div className="result-box result-error">
        <div className="result-status">✗ Error</div>
        <p className="result-message">{message}</p>
      </div>
    )
  }

  let parsed: unknown = null
  try { parsed = JSON.parse(text) } catch { /* raw text */ }

  return (
    <div className="result-box result-success">
      <div className="result-status">✓ Success</div>
      {parsed !== null ? <ResultJson data={parsed} /> : <p className="result-message">{text}</p>}
    </div>
  )
}

function ResultJson({ data }: { data: unknown }) {
  if (Array.isArray(data)) {
    const items = data as Record<string, unknown>[]
    return (
      <div>
        <p className="result-count">
          {items.length} record{items.length !== 1 ? 's' : ''}
        </p>
        <div className="result-list">
          {items.map((item, i) => <ObjectCard key={i} obj={item} index={i + 1} />)}
        </div>
      </div>
    )
  }
  if (typeof data === 'object' && data !== null) {
    return <ObjectCard obj={data as Record<string, unknown>} />
  }
  return <p className="result-message">{String(data)}</p>
}

const SKIP_KEYS = new Set(['version', 'stack', 'details', 'errorId', 'customer'])

const KEY_LABELS: Record<string, string> = {
  id:           'ID',
  customerName: 'Customer',
  item:         'Item',
  quantity:     'Qty',
  price:        'Price',
  status:       'Status',
  createdAt:    'Created',
  updatedAt:    'Updated',
  name:         'Name',
  email:        'Email',
  message:      'Message',
  deletedOrders:'Orders Deleted',
}

const STATUS_COLORS: Record<string, string> = {
  NEW:        '#42be65',
  PROCESSING: '#f1c21b',
  SHIPPED:    '#33b1ff',
  DELIVERED:  '#24a148',
  CANCELLED:  '#da1e28',
}

function ObjectCard({ obj, index }: { obj: Record<string, unknown>; index?: number }) {
  const entries = Object.entries(obj).filter(([k]) => !SKIP_KEYS.has(k))
  return (
    <div className="result-card">
      {index !== undefined && (
        <div className="result-card-index">#{index}</div>
      )}
      {entries.map(([key, val]) => (
        <div key={key} className="result-row">
          <span className="result-key">{KEY_LABELS[key] ?? camelToLabel(key)}</span>
          <span
            className="result-val"
            style={key === 'status' ? { color: STATUS_COLORS[String(val)] ?? 'inherit', fontWeight: 600 } : undefined}
          >
            {formatVal(key, val)}
          </span>
        </div>
      ))}
    </div>
  )
}

function camelToLabel(key: string): string {
  return key.replace(/([A-Z])/g, ' $1').replace(/^./, s => s.toUpperCase())
}

function formatVal(key: string, val: unknown): string {
  if (val === null || val === undefined) return '—'
  if (key === 'price') return `$${Number(val).toFixed(2)}`
  if (key === 'createdAt' || key === 'updatedAt') {
    try { return new Date(String(val)).toLocaleString() } catch { return String(val) }
  }
  return String(val)
}
