package com.example.rag;

import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

/**
 * The "retrieve → augment → generate" half of RAG.
 *
 * <p>Given a dispute, it semantically retrieves the most relevant policy chunks,
 * hands them to the model as numbered excerpts, and asks for an answer that cites
 * them by marker. The system prompt forbids inventing rules — the model may only
 * use what was retrieved. That grounding is the whole point of RAG: the answer is
 * traceable to real policy text, not the model's memory.
 *
 * <p>(Spring AI also offers a one-line shortcut — {@code QuestionAnswerAdvisor} —
 * that does retrieve+augment for you. We do it explicitly here so every step is
 * visible and the citations are ours to shape.)
 */
@Service
public class DisputeResolver {

    private static final String SYSTEM = """
            You are a card-dispute analyst. Answer ONLY using the numbered policy
            excerpts provided below. Cite every excerpt you rely on by its [n]
            marker. If the excerpts do not cover the question, say so plainly —
            never invent a reason code, deadline, or rule.""";

    // LESSON (from real runs): retrieval RECALL is the quality ceiling of RAG.
    // With topK=3 the two reason-code chunks often crowded out the time-limit or
    // evidence chunk needed to fully answer "by when?" or "what evidence?", so
    // answers came out partial — even though generation was always faithful to
    // what it was given. Raising topK (here to 5, cheap on an 11-chunk corpus)
    // improves recall; at scale you'd chunk better, rerank, or query per
    // sub-question instead of just widening topK.
    private static final int TOP_K = 5;

    private final VectorStore vectorStore;
    private final ChatClient chatClient;

    public DisputeResolver(VectorStore vectorStore, ChatModel chatModel) {
        this.vectorStore = vectorStore;
        this.chatClient = ChatClient.builder(chatModel).build();
    }

    public ResolvedDispute resolve(String dispute) {
        List<Document> hits = vectorStore.similaritySearch(
                SearchRequest.builder().query(dispute).topK(TOP_K).build());

        StringBuilder excerpts = new StringBuilder();
        List<String> sources = new ArrayList<>();
        for (int i = 0; i < hits.size(); i++) {
            Document doc = hits.get(i);
            String source = String.valueOf(doc.getMetadata().get("source"));
            sources.add(source);
            excerpts.append("[").append(i + 1).append("] (").append(source).append(")\n")
                    .append(doc.getText()).append("\n\n");
        }

        String answer = chatClient.prompt()
                .system(SYSTEM)
                .user("Dispute:\n" + dispute + "\n\nPolicy excerpts:\n" + excerpts)
                .call()
                .content();

        return new ResolvedDispute(answer, sources);
    }
}
