package com.agentbridge.agent.bob;

import java.util.List;

/**
 * Result returned by IBM Bob after a code generation task completes.
 *
 * <p>On success: {@code success=true}, {@code files} contains relative paths of all
 * files created/modified/deleted, and {@code summary} is Bob's description of the work.
 *
 * <p>On failure: {@code success=false} and {@code errorMessage} explains what went wrong.
 */
public class BobResult {

    private boolean success;
    private List<String> files;      // relative paths of files created/modified/deleted
    private String summary;          // Bob's human-readable description of what was done
    private String errorMessage;     // present only when success=false

    public BobResult() {}

    private BobResult(boolean success, List<String> files, String summary, String errorMessage) {
        this.success = success;
        this.files = files;
        this.summary = summary;
        this.errorMessage = errorMessage;
    }

    public static BobResult success(List<String> files, String summary) {
        return new BobResult(true, files, summary, null);
    }

    public static BobResult failure(String errorMessage) {
        return new BobResult(false, List.of(), null, errorMessage);
    }

    public boolean isSuccess() { return success; }

    public List<String> getFiles() { return files != null ? files : List.of(); }

    public String getSummary() { return summary; }

    public String getErrorMessage() { return errorMessage; }

    @Override
    public String toString() {
        return success
                ? "BobResult{success=true, files=" + files + "}"
                : "BobResult{success=false, error='" + errorMessage + "'}";
    }
}
