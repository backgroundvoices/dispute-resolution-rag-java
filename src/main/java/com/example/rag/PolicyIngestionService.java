package com.example.rag;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

/**
 * Loads the policy corpus, splits it into chunks, and stores them in the
 * {@link VectorStore} — which embeds each chunk with the Ollama embedding model.
 * This is the "index" half of RAG (the "retrieve + generate" half is
 * {@link DisputeResolver}).
 *
 * <p>Chunking here is simple — one chunk per paragraph, which suits short policy
 * clauses and keeps each retrievable unit about one rule. For long documents you
 * would reach for Spring AI's {@code TokenTextSplitter} instead.
 */
@Component
public class PolicyIngestionService {

    private final VectorStore vectorStore;
    private final ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();

    public PolicyIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    /** Read every policy file, chunk it, embed + store the chunks. Returns the count. */
    public int ingest() throws IOException {
        List<Document> chunks = new ArrayList<>();
        for (Resource file : resolver.getResources("classpath:policies/*.md")) {
            String source = file.getFilename();
            String text = new String(file.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            for (String paragraph : text.split("\\n\\s*\\n")) {
                String chunk = paragraph.strip();
                if (chunk.isEmpty() || chunk.startsWith("#")) {
                    continue; // skip blank lines and the markdown title
                }
                chunks.add(new Document(chunk, Map.of("source", source)));
            }
        }
        vectorStore.add(chunks);
        return chunks.size();
    }
}
