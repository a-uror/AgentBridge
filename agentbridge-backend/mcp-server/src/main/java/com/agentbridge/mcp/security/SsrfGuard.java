package com.agentbridge.mcp.security;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.ForbiddenException;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.net.InetAddress;
import java.net.URL;
import java.util.List;

@ApplicationScoped
public class SsrfGuard {

    private static final List<String> BLOCKED_PREFIXES = List.of(
        "169.254.", "10.", "172.16.", "172.17.", "192.168.",
        "0.", "[::1]", "metadata.google.", "metadata.azure."
    );

    @Inject
    @ConfigProperty(name = "agentbridge.ssrf.allow-localhost", defaultValue = "true")
    boolean allowLocalhost;

    public void validate(String url) throws Exception {
        // Extract host from URL
        String host = new URL(url).getHost();
        
        // Resolve InetAddress
        InetAddress addr = InetAddress.getByName(host);
        String ip = addr.getHostAddress();
        
        // Allow localhost if configured
        if (allowLocalhost && (ip.equals("127.0.0.1") || ip.equals("0:0:0:0:0:0:0:1"))) {
            return;
        }
        
        // Check blocked prefixes
        for (String prefix : BLOCKED_PREFIXES) {
            if (ip.startsWith(prefix) || host.startsWith(prefix)) {
                throw new ForbiddenException("SSRF blocked: " + host);
            }
        }
    }
}

// Made with Bob
