package com.agentbridge.mcp.security;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.net.http.HttpRequest;

@ApplicationScoped
public class ServiceTokenInjector {

    @Inject
    @ConfigProperty(name = "agentbridge.service.token")
    String serviceToken;

    public void inject(HttpRequest.Builder requestBuilder) {
        requestBuilder.header("X-Service-Token", serviceToken);
    }
}

// Made with Bob
