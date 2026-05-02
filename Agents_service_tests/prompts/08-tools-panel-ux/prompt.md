# Bob Task 08 — Search + Sort in Tools Panel

## Context
UI polish for judges. Shows Bob can improve frontend code, not just backend.
A searchable tool list is also genuinely useful during live demo navigation.

## Files to Open in Bob Before Pasting
- `agentbridge-frontend/dashboard/src/components/ToolsPanel.tsx`

## Bob Prompt

```
Improve ToolsPanel.tsx with these UX enhancements. Do not add any new npm dependencies.

1. Add a filter text input below the panel-header div:
   - Style: full width, background var(--bg-elevated), border var(--border), border-radius var(--radius), padding 0.375rem 0.625rem, color var(--text-primary), font-size 0.8125rem, outline none on focus border-color var(--accent-blue)
   - Placeholder: "Filter tools…"
   - Controlled by a useState<string>('') hook named filterQuery

2. Add a sort toggle button next to the Refresh button in the header:
   - Cycles through: 'az' (A→Z) | 'method' (by HTTP method) | 'new' (newly added first)
   - Button label shows the current mode: "A→Z", "Method", or "★ New"
   - Use the .btn-ghost class

3. Apply filtering and sorting to the tools array before rendering tool cards:
   - Filter: case-insensitive match on tool.name OR tool.description
   - Sort az: tool.name.localeCompare(...)
   - Sort method: order GET < POST < PUT < DELETE < PATCH alphabetically within groups
   - Sort new: newlyAdded tools first, then by name

4. Show a "Showing X of Y tools" line below the filter input when filterQuery is non-empty

5. When filter is active and no tools match, show: "No tools match '<filterQuery>'"
```

## Before / After
Save files to `prompts/08-tools-panel-ux/before/` and `after/`
