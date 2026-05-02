package com.agentbridge.mcp.registry;

import com.agentbridge.scanner.OpenApiScanner;
import com.agentbridge.scanner.model.ToolDefinition;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.context.Initialized;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.ConfigProvider;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

@ApplicationScoped
public class ToolRegistryStartup {

    @Inject
    ToolRegistry toolRegistry;

    private final OpenApiScanner openApiScanner = new OpenApiScanner();

    void onStart(@Observes @Initialized(ApplicationScoped.class) Object event) {
        String baseUrl = ConfigProvider.getConfig()
            .getOptionalValue("agentbridge.enterprise.base-url", String.class)
            .orElse("http://localhost:8090");
        List<String> allowedBackends = List.of(
            ConfigProvider.getConfig()
                .getOptionalValue("agentbridge.backend.allowlist", String.class)
                .orElse("http://localhost:8090")
                .split(",")
        );

        System.out.println("ToolRegistryStartup: baseUrl=[" + baseUrl + "]");
        int maxRetries = 10;
        int retryDelaySeconds = 3;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                HttpClient client = HttpClient.newHttpClient();
                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/q/openapi?format=json"))
                    .GET()
                    .build();
                HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    List<ToolDefinition> tools = openApiScanner.scan(
                        response.body(), baseUrl, allowedBackends);
                    toolRegistry.registerAll(tools);
                    System.out.println("ToolRegistryStartup: registered "
                        + tools.size() + " tools on attempt " + attempt);
                    return;
                }
                System.out.println("ToolRegistryStartup: attempt " + attempt
                    + " got status " + response.statusCode());
            } catch (Exception e) {
                System.out.println("ToolRegistryStartup: attempt " + attempt
                    + " failed — " + e.getMessage());
            }
            try {
                Thread.sleep(retryDelaySeconds * 1000L);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        System.out.println("ToolRegistryStartup: gave up after " + maxRetries
            + " attempts. Call /mcp/refresh manually.");
    }
}
