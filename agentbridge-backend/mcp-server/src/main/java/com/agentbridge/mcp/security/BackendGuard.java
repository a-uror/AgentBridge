package com.agentbridge.mcp.security;

import com.agentbridge.mcp.audit.AuditLogger;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.List;

@ApplicationScoped
public class BackendGuard {

    @Inject
    AuditLogger auditLogger;

    @Inject
    @ConfigProperty(name = "agentbridge.backend.allowlist")
    List<String> allowedBackends;

    public void validate(String targetUrl) {
        boolean isAllowed = false;
        for (String allowedBackend : allowedBackends) {
            if (targetUrl.startsWith(allowedBackend)) {
                isAllowed = true;
                break;
            }
        }

        if (!isAllowed) {
            auditLogger.logBlocked(targetUrl, "BACKEND_NOT_ALLOWLISTED");
            throw new jakarta.ws.rs.ForbiddenException("Backend URL not in allowlist: " + targetUrl);
        }
    }
}

// Made with Bob
