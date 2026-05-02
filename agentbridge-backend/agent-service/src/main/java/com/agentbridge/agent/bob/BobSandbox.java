package com.agentbridge.agent.bob;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/**
 * Security sandbox for IBM Bob code generation.
 *
 * <p>Enforces three rules before any Bob operation is permitted:
 * <ol>
 *   <li><strong>Sandbox root</strong> — the target file must resolve to a path
 *       that is inside the configured sandbox directory. Path traversal sequences
 *       ({@code ../}, {@code ./../../}) are blocked.</li>
 *   <li><strong>Extension allowlist</strong> — only files with allowed extensions
 *       (.java, .properties, .sql by default) may be written.</li>
 *   <li><strong>Protected files</strong> — specific filenames that must never be
 *       modified by Bob (pom.xml, .env, application.properties).</li>
 * </ol>
 *
 * <p>Also validates that the {@code action} string is one of the recognised Bob
 * operations to prevent injection of arbitrary commands.
 *
 * <p>Corresponds to AC-9: "Bob cannot write files outside enterprise-service/ sandbox".
 */
@ApplicationScoped
public class BobSandbox {

    private static final Set<String> ALLOWED_ACTIONS = Set.of(
            "create", "update", "remove", "fix", "test", "refactor"
    );

    @ConfigProperty(name = "agentbridge.bob.sandbox.root", defaultValue = "enterprise-service/src")
    String sandboxRoot;

    @ConfigProperty(name = "agentbridge.bob.sandbox.allowed-extensions", defaultValue = ".java,.properties,.sql")
    List<String> allowedExtensions;

    @ConfigProperty(name = "agentbridge.bob.sandbox.blocked-paths", defaultValue = "pom.xml,.env,application.properties")
    List<String> blockedPaths;

    public BobSandbox() {}

    // Package-private constructor for unit tests — avoids CDI container requirement.
    BobSandbox(String sandboxRoot, List<String> allowedExtensions, List<String> blockedPaths) {
        this.sandboxRoot = sandboxRoot;
        this.allowedExtensions = allowedExtensions;
        this.blockedPaths = blockedPaths;
    }

    /**
     * Validates that the given file path is inside the sandbox and safe to write.
     *
     * @param filePath the absolute or relative path Bob intends to write
     * @throws SecurityException if the path violates any sandbox rule
     */
    public void validateTarget(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            throw new SecurityException("Bob target path must not be blank");
        }

        Path normalized;
        Path sandbox;
        try {
            normalized = Path.of(filePath).normalize().toAbsolutePath();
            sandbox = Path.of(sandboxRoot).normalize().toAbsolutePath();
        } catch (InvalidPathException e) {
            throw new SecurityException("Invalid path syntax: " + filePath);
        }

        // Rule 1: must be within sandbox root (prevents path traversal escape)
        if (!normalized.startsWith(sandbox)) {
            throw new SecurityException(
                    "Bob path escape blocked: '" + filePath +
                    "' is outside sandbox root '" + sandboxRoot + "'");
        }

        // Rule 2: extension must be in the allowlist
        String fileName = normalized.getFileName().toString();
        String ext = fileName.contains(".") ? fileName.substring(fileName.lastIndexOf('.')) : "";
        if (!allowedExtensions.contains(ext)) {
            throw new SecurityException(
                    "Bob blocked file type '" + ext + "' — allowed types: " + allowedExtensions);
        }

        // Rule 3: must not be a protected filename
        String relative = sandbox.relativize(normalized).toString().replace('\\', '/');
        boolean isBlocked = blockedPaths.stream()
                .anyMatch(blocked -> relative.endsWith(blocked) || fileName.equals(blocked));
        if (isBlocked) {
            throw new SecurityException(
                    "Bob blocked protected file: '" + relative + "'");
        }
    }

    /**
     * Validates that the action is an approved Bob operation.
     *
     * @param action the action string (create, update, remove, fix, test, refactor)
     * @throws SecurityException if the action is not in the approved set
     */
    public void validateAction(String action) {
        if (action == null || !ALLOWED_ACTIONS.contains(action.toLowerCase().trim())) {
            throw new SecurityException(
                    "Unknown Bob action: '" + action + "' — allowed: " + ALLOWED_ACTIONS);
        }
    }
}
