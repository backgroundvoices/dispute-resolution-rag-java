package com.example.rag;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RagConfig {

    /**
     * The vector store, behind Spring AI's {@link VectorStore} interface.
     * SimpleVectorStore is in-memory (file-persistable) — zero infrastructure, so
     * the tutorial runs anywhere. To go to production, swap this one bean for
     * PgVectorStore / Pinecone / etc.; nothing else changes.
     */
    @Bean
    VectorStore vectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }
}
