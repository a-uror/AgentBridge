package com.agentbridge.agent.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.HealthCheckResponseBuilder;
import org.eclipse.microprofile.health.Readiness;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Readiness probe: agent-service is ready only when Ollama answers.
 */
@Readiness
@ApplicationScoped
public class OllamaHealthCheck implements HealthCheck {

    @ConfigProperty(name = "quarkus.langchain4j.ollama.base-url", defaultValue = "http://localhost:11434")
    String ollamaBaseUrl;

    @ConfigProperty(name = "quarkus.langchain4j.ollama.chat-model.model-id", defaultValue = "llama3.1")
    String modelId;

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();

    @Override
    public HealthCheckResponse call() {
        HealthCheckResponseBuilder builder = HealthCheckResponse.named("ollama")
                .withData("provider", "ollama")
                .withData("model", modelId)
                .withData("baseUrl", ollamaBaseUrl);

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(trimSlash(ollamaBaseUrl) + "/api/tags"))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                boolean modelPresent = response.body() != null
                        && response.body().contains(modelId.split(":")[0]);
                builder.withData("reachable", "true")
                        .withData("modelListed", String.valueOf(modelPresent));
                return modelPresent ? builder.up().build() : builder.down().build();
            }
            builder.withData("reachable", "false")
                    .withData("httpStatus", String.valueOf(response.statusCode()));
            return builder.down().build();
        } catch (Exception e) {
            builder.withData("reachable", "false")
                    .withData("error", e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName());
            return builder.down().build();
        }
    }

    private static String trimSlash(String url) {
        if (url == null || url.isBlank()) {
            return "http://localhost:11434";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
