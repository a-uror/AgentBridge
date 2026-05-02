package com.agentbridge.agent.bob;

/**
 * Request payload sent to IBM Bob for code generation, modification, or removal.
 *
 * <p>The {@code action} field controls what Bob does:
 * <ul>
 *   <li>{@code create}   — generate a new endpoint, entity, or feature</li>
 *   <li>{@code update}   — modify an existing file or endpoint</li>
 *   <li>{@code remove}   — delete a deprecated endpoint or class</li>
 *   <li>{@code fix}      — repair a bug in existing code</li>
 *   <li>{@code test}     — generate unit tests for an existing endpoint</li>
 *   <li>{@code refactor} — restructure code without changing behaviour</li>
 * </ul>
 */
public class BobRequest {

    private String action;       // create | update | remove | fix | test | refactor
    private String description;  // natural-language specification of what to build
    private String targetPath;   // optional: restrict Bob to a specific file/package path

    public BobRequest() {}

    public BobRequest(String action, String description, String targetPath) {
        this.action = action;
        this.description = description;
        this.targetPath = targetPath;
    }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getTargetPath() { return targetPath; }
    public void setTargetPath(String targetPath) { this.targetPath = targetPath; }

    @Override
    public String toString() {
        return "BobRequest{action='" + action + "', description='" + description + "'}";
    }
}
