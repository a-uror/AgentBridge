package com.agentbridge.agent.bob;

/**
 * Strategy interface for IBM Bob code generation.
 *
 * <p>Two implementations are provided:
 * <ul>
 *   <li>{@link BobApiClient} — calls Bob's HTTP REST API (primary, port 3001)</li>
 *   <li>{@link BobCliClient} — invokes Bob as a CLI subprocess (fallback)</li>
 * </ul>
 *
 * <p>{@link BobApiClient} is the CDI {@code @Default} bean; it automatically
 * falls back to simulation mode when the Bob API is unreachable so the demo
 * can proceed even without a live Bob instance.
 */
public interface BobClient {

    /**
     * Submits a code generation task to IBM Bob and blocks until completion.
     *
     * @param request the action and natural-language description to generate
     * @return a result containing the files written and a summary, or a failure description
     */
    BobResult generate(BobRequest request);
}
