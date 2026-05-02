# Bob Task 10 — Chat Export and Copy Features

## Context
Final polish pass. Copy-per-message lets judges copy exact agent output.
Export-conversation creates a file artifact that proves the demo worked.
Both features also make the dashboard more "real-world adoption ready" (Design criterion).

## Files to Open in Bob Before Pasting
- `agentbridge-frontend/dashboard/src/components/ChatPanel.tsx`

## Bob Prompt

```
Add two polish features to ChatPanel.tsx. No new npm dependencies.

1. Per-message copy button on assistant (not user) bubbles:
   - Add a useState<number | null>(null) hook named copiedIndex
   - On each assistant chat-bubble div, add a small "Copy" button that:
     * Appears with opacity 0.6 normally, 1 on hover (use CSS inline style)
     * Is positioned absolutely at top-right of the bubble (position: relative on the parent, absolute on the button)
     * Calls navigator.clipboard.writeText(msg.content) on click
     * Sets copiedIndex to i for 1.5 seconds (setTimeout), then resets to null
     * Shows "Copied!" text when copiedIndex === i, "Copy" otherwise
   - Style: btn btn-ghost, font-size 0.6875rem, padding 0.15rem 0.4rem

2. Export conversation button in the panel-header div (next to the existing Clear button):
   - Label: "Export"
   - On click:
     * Build a string with each message: "[HH:MM:SS] User: ...\n" or "[HH:MM:SS] Agent: ...\n"
     * Create a Blob with type 'text/plain'
     * Create a URL with URL.createObjectURL(blob)
     * Create a temporary <a> element, set href and download="agentbridge-chat-YYYY-MM-DD.txt"
     * Click it programmatically, then URL.revokeObjectURL(url)
   - Disabled when messages.length <= 1 (only the welcome message)
```

## Before / After
Save files to `prompts/10-chat-export/before/` and `after/`
