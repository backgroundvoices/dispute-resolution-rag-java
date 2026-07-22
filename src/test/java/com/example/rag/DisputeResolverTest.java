package com.example.rag;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetSocketAddress;
import java.net.Socket;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test for the whole RAG loop — real calls, no mocks. Ingests the policy
 * corpus, resolves a dispute, and asserts the two things that make RAG RAG:
 * retrieval brought back the governing policy document, and the generated answer
 * is grounded in it (cites the correct reason code that only appears in the
 * retrieved text). Skips when Ollama isn't reachable.
 *
 * <p>{@code @ActiveProfiles("test")} keeps the demo runner from firing on startup.
 */
@SpringBootTest
@ActiveProfiles("test")
class DisputeResolverTest {

    @Autowired
    private PolicyIngestionService ingestion;

    @Autowired
    private DisputeResolver resolver;

    @Test
    void retrievesTheGoverningRuleAndGroundsTheAnswer() throws Exception {
        Assumptions.assumeTrue(ollamaReachable(), "Ollama not reachable at 127.0.0.1:11434");

        ingestion.ingest();

        ResolvedDispute resolved = resolver.resolve(
                "Someone disputes a $1,200 online purchase they say they never made; "
                + "there was no 3-D Secure authentication. What reason code is this?");

        // Retrieval surfaced the governing policy document...
        assertThat(resolved.sources()).contains("reason-codes.md");
        // ...and the answer is grounded in it (10.4 only appears in the retrieved text).
        assertThat(resolved.answer()).contains("10.4");
    }

    private static boolean ollamaReachable() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", 11434), 1500);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
