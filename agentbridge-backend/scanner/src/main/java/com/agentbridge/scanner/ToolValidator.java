package com.agentbridge.scanner;

import com.agentbridge.scanner.model.ToolDefinition;

import java.util.List;
import java.util.Set;

public class ToolValidator {

    public boolean isValid(ToolDefinition tool, List<String> allowedBaseUrls) {
        // Check tool name
        if (tool.getName() == null || !tool.getName().matches("^[a-zA-Z][a-zA-Z0-9]*$")) {
            return false;
        }
        
        // Check endpoint mapping exists
        if (tool.getEndpointMapping() == null) {
            return false;
        }
        
        // Check service URL exists
        String serviceUrl = tool.getEndpointMapping().getServiceUrl();
        if (serviceUrl == null) {
            return false;
        }
        
        // Check if service URL starts with any allowed base URL
        boolean urlMatches = false;
        for (String allowedUrl : allowedBaseUrls) {
            if (serviceUrl.startsWith(allowedUrl)) {
                urlMatches = true;
                break;
            }
        }
        if (!urlMatches) {
            return false;
        }
        
        // Check path for security issues
        String path = tool.getEndpointMapping().getPath();
        if (path != null && (path.contains("..") || path.contains("//"))) {
            return false;
        }
        
        // Check HTTP method
        Set<String> validMethods = Set.of("GET", "POST", "PUT", "DELETE", "PATCH");
        String method = tool.getEndpointMapping().getMethod();
        if (method == null || !validMethods.contains(method.toUpperCase())) {
            return false;
        }
        
        return true;
    }
}

// Made with Bob
