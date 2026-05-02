package com.agentbridge.agent.bob;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * IBM Bob CLI client — invokes Bob as a subprocess via {@link ProcessBuilder}.
 *
 * <p>This is a secondary client used when the HTTP API ({@link BobApiClient}) is
 * not available and an explicit CLI fallback is configured. It runs:
 * <pre>bob generate "&lt;action&gt;: &lt;description&gt;"</pre>
 *
 * <p>Bob CLI output is parsed for lines beginning with {@code Created:},
 * {@code Modified:}, or {@code Deleted:} to extract the list of affected files.
 *
 * <p>Configuration:
 * <pre>
 * agentbridge.bob.cli.command=bob
 * agentbridge.bob.cli.working-dir=.
 * agentbridge.bob.cli.timeout-seconds=120
 * </pre>
 */
@ApplicationScoped
public class BobCliClient {

    private static final Logger log = LoggerFactory.getLogger(BobCliClient.class);

    @ConfigProperty(name = "agentbridge.bob.cli.command", defaultValue = "bob")
    String bobCommand;

    @ConfigProperty(name = "agentbridge.bob.cli.working-dir", defaultValue = ".")
    String workingDir;

    @ConfigProperty(name = "agentbridge.bob.cli.timeout-seconds", defaultValue = "120")
    long timeoutSeconds;

    /**
     * Invokes: {@code bob generate "<action>: <description>"}
     */
    public BobResult generate(BobRequest request) {
        List<String> command = List.of(
                bobCommand,
                "generate",
                request.getAction() + ": " + request.getDescription()
        );

        log.info("Invoking Bob CLI: {}", String.join(" ", command));

        try {
            ProcessBuilder pb = new ProcessBuilder(command);
            pb.directory(new File(workingDir));
            pb.redirectErrorStream(true);

            Process process = pb.start();
            String output;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                output = reader.lines().collect(Collectors.joining("\n"));
            }

            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return BobResult.failure("Bob CLI timed out after " + timeoutSeconds + "s");
            }

            int exitCode = process.exitValue();
            if (exitCode != 0) {
                return BobResult.failure("Bob CLI exited with code " + exitCode + ": " + output);
            }

            List<String> files = new ArrayList<>();
            for (String line : output.split("\n")) {
                if (line.startsWith("Created:") || line.startsWith("Modified:") || line.startsWith("Deleted:")) {
                    files.add(line.split(":\\s*", 2)[1].trim());
                }
            }

            log.info("Bob CLI completed: {} file(s) affected", files.size());
            return BobResult.success(files, output);

        } catch (Exception e) {
            log.error("Bob CLI invocation failed: {}", e.getMessage());
            return BobResult.failure("Bob CLI error: " + e.getMessage());
        }
    }
}
