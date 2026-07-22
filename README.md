# Dispute Resolution RAG — Spring Boot + Spring AI

A **Retrieval-Augmented Generation** service that answers card-dispute questions
**grounded in a policy corpus** — it retrieves the governing chargeback rules and
has the model draft a resolution that **cites the rules it used** and never invents
one. Built with **Spring Boot**, **Spring AI**, and **Gradle**, running **100%
locally and for free** on [Ollama](https://ollama.com). No API key, no cloud, no cost.

RAG is the pattern behind "chat with your documents": instead of relying on what a
model memorized, you **retrieve** the relevant text at query time and **ground** the
answer in it. The domain here is chargeback policy, but the pipeline transfers to any
knowledge base.

## What you'll learn

- **Embeddings & a vector store** — turn policy text into vectors and search it by
  meaning (`nomic-embed-text` + Spring AI's `VectorStore`).
- **Chunking & ingestion** — split documents into retrievable units and index them.
- **Retrieve → augment → generate** — the core RAG loop, done explicitly so every
  step is visible.
- **Citations & grounding** — the answer must cite the retrieved excerpts and stay
  within them.
- **Retrieval recall** — the real quality ceiling of RAG (see the lesson below).

## How it works

```mermaid
flowchart TB
  subgraph INGEST["index (once)"]
    direction TB
    P["policy docs<br/>(reason codes · time limits · evidence)"]:::io
    C["chunk (one rule per chunk)"]:::code
    E["embed · nomic-embed-text"]:::llm
    V[("VectorStore<br/>(SimpleVectorStore, in-memory)")]:::store
    P --> C --> E --> V
  end

  subgraph QUERY["resolve (per dispute)"]
    direction TB
    Q["dispute question"]:::io
    R["similaritySearch topK"]:::code
    G["generate · qwen2.5:3b<br/>answer cites [n], no invented rules"]:::llm
    A["grounded, cited resolution + sources"]:::io
    Q --> R --> G --> A
  end

  V -. retrieved excerpts .-> R

  classDef io fill:#16202b,stroke:#16202b,color:#ffffff;
  classDef llm fill:#0f766e,stroke:#0b5c56,color:#ffffff;
  classDef code fill:#334155,stroke:#1e293b,color:#ffffff;
  classDef store fill:#b45309,stroke:#8a3f07,color:#ffffff;
```

## The lesson that matters most: retrieval is the ceiling

RAG answers are only as good as what retrieval brings back. On real runs, `topK=3`
sometimes returned two reason-code chunks and **missed the time-limit chunk** needed
to answer *"by when must the merchant respond?"* — so the answer came out partial,
even though generation was perfectly faithful to what it was given. The fix here is a
larger `topK` (cheap on a small corpus); at scale you'd **chunk better, add a
reranker, or query per sub-question**. Grounding keeps the model honest; **recall**
decides whether it has the facts to be honest *about*.

## Swappable vector store (one interface, many backends)

The store sits behind Spring AI's `VectorStore` interface. This tutorial uses
`SimpleVectorStore` (in-memory, zero infrastructure) so it runs anywhere. Going to
production is a **one-bean change** in `RagConfig` — point it at `PgVectorStore`
(Postgres + pgvector), Pinecone, etc. Nothing else in the app changes.

## Prerequisites

- **JDK 17+** (built for 17; verified on JDK 25). **No Gradle install needed** — the
  repo ships the Gradle wrapper (`./gradlew`).
- **[Ollama](https://ollama.com)** running locally with **two** models:

```bash
ollama serve
ollama pull qwen2.5:3b          # generation
ollama pull nomic-embed-text    # embeddings
```

## Run it

```bash
# The demo — ingest the corpus, then resolve two disputes with citations:
./gradlew bootRun
# (or: ./gradlew bootJar && java -jar build/libs/dispute-resolution-rag-0.1.0.jar)

# The smoke test — real calls; auto-skips if Ollama isn't running:
./gradlew test
```

Example output:

```
[ingested 11 policy chunks into the vector store]
==============================================================================
DISPUTE: A cardholder says they never received a $340 laptop stand ...
  ... Reason code 13.1 — Merchandise or Services Not Received ... [1] time-limits.md ...
retrieved sources: [time-limits.md, reason-codes.md, ...]
```

## Project layout

```
.
├── build.gradle / settings.gradle / gradlew ...   # Gradle (wrapper-pinned 9.6.1)
├── src/main/java/com/example/rag/
│   ├── DisputeRagApplication.java     # app + demo runner
│   ├── RagConfig.java                 # the VectorStore bean (swap here for prod)
│   ├── PolicyIngestionService.java    # load → chunk → embed → store  (the "index")
│   ├── DisputeResolver.java           # retrieve → augment → generate (the "query")
│   └── ResolvedDispute.java           # answer + retrieved sources
├── src/main/resources/
│   ├── application.properties         # Ollama models + config
│   └── policies/*.md                  # the (fictional) policy corpus
└── src/test/java/.../DisputeResolverTest.java
```

## Where to go next

- **pgvector** — run Postgres with the `vector` extension and swap `RagConfig` to
  `PgVectorStore`; the rest of the app is unchanged.
- **Reranking** — retrieve a wider set, then rerank to the best few before generating.
- **Spring AI's `QuestionAnswerAdvisor`** — the one-line version of retrieve+augment,
  once you've seen the explicit loop here.
- **Evals** — measure retrieval precision@k and answer faithfulness on a labeled set;
  the single most valuable habit for taking RAG from demo to trustworthy.

## License

MIT — see [LICENSE](LICENSE). Use it, fork it, teach with it.
