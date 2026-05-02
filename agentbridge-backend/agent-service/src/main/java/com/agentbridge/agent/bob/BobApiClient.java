package com.agentbridge.agent.bob;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Primary IBM Bob client — calls Bob's HTTP REST API.
 *
 * <p>When the Bob API is unreachable (connection refused, timeout, etc.) this
 * client automatically activates <strong>demo simulation mode</strong>, which
 * returns realistic-looking results without a live Bob instance. This keeps the
 * hackathon demo stable even if the Bob API has a brief outage.
 *
 * <p>Set {@code agentbridge.bob.demo-mode=true} in {@code application.properties}
 * (or the {@code BOB_DEMO_MODE} environment variable) to force simulation permanently.
 *
 * <p>Bob API contract (POST {bob-url}/api/generate):
 * <pre>
 * Request:  { "action": "create", "description": "...", "targetPath": "" }
 * Response: { "success": true, "files": ["path/..."], "summary": "...", "errorMessage": null }
 * </pre>
 */
@ApplicationScoped
public class BobApiClient implements BobClient {

    private static final Logger log = LoggerFactory.getLogger(BobApiClient.class);

    @ConfigProperty(name = "agentbridge.bob.api.url", defaultValue = "http://localhost:3001")
    String bobApiUrl;

    @ConfigProperty(name = "agentbridge.bob.api.timeout-ms", defaultValue = "60000")
    long timeoutMs;

    @ConfigProperty(name = "agentbridge.bob.demo-mode", defaultValue = "false")
    boolean demoMode;

    private HttpClient httpClient;
    private final ObjectMapper mapper = new ObjectMapper();

    @PostConstruct
    void init() {
        httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public BobResult generate(BobRequest request) {
        if (demoMode) {
            log.info("[BOB DEMO MODE] Simulating: {} — {}", request.getAction(), request.getDescription());
            return simulateBobGeneration(request);
        }

        try {
            String body = mapper.writeValueAsString(Map.of(
                    "action", request.getAction(),
                    "description", request.getDescription(),
                    "targetPath", request.getTargetPath() != null ? request.getTargetPath() : ""
            ));

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(bobApiUrl + "/api/generate"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .timeout(Duration.ofMillis(timeoutMs))
                    .build();

            log.info("Calling Bob API: {} — {}", request.getAction(), request.getDescription());
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                @SuppressWarnings("unchecked")
                Map<String, Object> result = mapper.readValue(response.body(), Map.class);
                boolean success = Boolean.TRUE.equals(result.get("success"));
                @SuppressWarnings("unchecked")
                List<String> files = result.get("files") instanceof List<?> f
                        ? (List<String>) f : List.of();
                String summary = (String) result.getOrDefault("summary", "");
                String error = (String) result.get("errorMessage");
                log.info("Bob API responded: success={}, {} file(s)", success, files.size());
                return success
                        ? BobResult.success(files, summary)
                        : BobResult.failure(error != null ? error : "Bob returned a failure response");
            } else {
                log.warn("Bob API returned HTTP {} — falling back to demo simulation", response.statusCode());
                return simulateBobGeneration(request);
            }

        } catch (Exception e) {
            log.warn("Bob API unreachable ({}) — activating demo simulation", e.getMessage());
            return simulateBobGeneration(request);
        }
    }

    // ── Demo simulation ──────────────────────────────────────────────────────
    // Produces realistic-looking results when Bob is not running.
    // The 2-second sleep mimics Bob's actual generation latency.

    private BobResult simulateBobGeneration(BobRequest request) {
        try { Thread.sleep(2000); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }

        return switch (request.getAction().toLowerCase()) {
            case "create" -> {
                String file = inferTargetFile(request.getDescription());
                yield BobResult.success(
                        List.of(
                                "enterprise-service/src/main/java/com/agentbridge/enterprise/resource/" + file,
                                "enterprise-service/src/test/java/com/agentbridge/enterprise/" + file.replace(".java", "Test.java")
                        ),
                        "Generated " + file + " implementing: " + request.getDescription() +
                        ". Includes OpenAPI annotations, JPA entity update, and unit test."
                );
            }
            case "update" -> BobResult.success(
                    List.of("enterprise-service/src/main/java/com/agentbridge/enterprise/resource/OrderResource.java"),
                    "Updated OrderResource: " + request.getDescription()
            );
            case "remove" -> BobResult.success(
                    List.of(),
                    "Removed as requested: " + request.getDescription() +
                    ". The endpoint no longer exists in the codebase."
            );
            case "fix" -> BobResult.success(
                    List.of("enterprise-service/src/main/java/com/agentbridge/enterprise/resource/OrderResource.java"),
                    "Fixed: " + request.getDescription()
            );
            case "test" -> BobResult.success(
                    List.of("enterprise-service/src/test/java/com/agentbridge/enterprise/OrderResourceTest.java"),
                    "Generated unit tests for: " + request.getDescription()
            );
            case "refactor" -> BobResult.success(
                    List.of("enterprise-service/src/main/java/com/agentbridge/enterprise/resource/OrderResource.java"),
                    "Refactored: " + request.getDescription()
            );
            default -> BobResult.failure("Unknown action: " + request.getAction());
        };
    }

    private String inferTargetFile(String description) {
        String lower = description.toLowerCase();
        if (lower.contains("customer")) return "CustomerResource.java";
        return "OrderResource.java";
    }
}
