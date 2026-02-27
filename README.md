# ai-multi-model

Java 17 + Spring Boot 3.3 app implementing:

- RAG ingestion/query flow using LiteLLM embeddings + Milvus vector storage
- LiteLLM as OpenAI gateway (`gpt-4o-mini` for chat, `text-embedding-3-small` for embeddings)
- Postgres observability persistence for metrics, logs, versions, and feedback
- Guardrails for prompt injection, token limit (`1000`), cost limit (`$2`)
- LiteLLM hooks for cross-cutting concerns (pre-call / post-call events)
- Semantic model routing with fallback (RouteLLM-style heuristic)

## Stack

- JDK 17
- Spring Boot 3.3.5
- Maven
- PostgreSQL
- Milvus standalone
- LiteLLM proxy
- Ollama (local fallback model host)

## Run dependencies (Docker Compose)

```bash
docker compose up -d postgres milvus-etcd milvus-minio milvus-standalone ollama litellm
```

Set `OPENAI_API_KEY` in shell before starting LiteLLM service.

## Build and run app

```bash
mvn clean install
mvn spring-boot:run
```

App runs on port `8081`.

## API endpoints

### 1) Ingest file into RAG

```bash
curl -X POST http://localhost:8081/api/v1/rag/ingest \
  -F "file=@/absolute/path/to/file.txt" \
  -F "documentId=doc-1"
```

### 2) Query with guardrails + observability

```bash
curl -X POST http://localhost:8081/api/v1/rag/query \
  -H "Content-Type: application/json" \
  -d '{"query":"Summarize the document","promptVersion":"v1","modelVersion":"openai-2026-01"}'
```

Response includes model, token usage, and per-request cost.

### 3) Save user feedback

```bash
curl -X POST http://localhost:8081/api/v1/feedback \
  -H "Content-Type: application/json" \
  -d '{"requestId":"<request-id>","rating":5,"comments":"Good response"}'
```

### 4) Track prompt and model versions

```bash
curl -X POST http://localhost:8081/api/v1/versions/prompt \
  -H "Content-Type: application/json" \
  -d '{"name":"default-rag","version":"v1","template":"Context: {context} Question: {query}"}'

curl -X POST http://localhost:8081/api/v1/versions/model \
  -H "Content-Type: application/json" \
  -d '{"modelName":"gpt-4o-mini","provider":"openai","version":"2026-01","active":true}'
```

### 5) LiteLLM hook endpoints

- `POST /api/v1/hooks/litellm/pre-call`
- `POST /api/v1/hooks/litellm/post-call`

`litellm-hooks/custom_callbacks.py` emits these webhook events for cross-cutting logging/metrics.

## Guardrails implemented

- Prompt injection pattern matching (`guardrails.prompt-injection-patterns`)
- Token limit guardrail (`guardrails.max-tokens = 1000`)
- Cost limit guardrail (`guardrails.max-cost-usd = 2.0`)

If violated, API returns `403` with `GUARDRAIL_BLOCKED`.

## Model routing (cheap vs premium)

- Reasoning-heavy prompts route to premium model alias: `reasoning-premium` (`gpt-4`)
- Summarization prompts route to cheap model alias: `summarization-cheap` (`gpt-3.5-turbo`)
- Default route uses `chat-default` (`gpt-4o-mini`)
- Fallback chain retries in order: `chat-default` -> `local-fallback`

Routing is semantic (keyword + intent based) and executed in `ModelRoutingService`.

## Notes

- Milvus insert API is called and a local in-memory fallback store is also kept for deterministic retrieval.
- Routing is currently fixed to one chat model and one embedding model; you can add a model router later without changing controller contracts.
