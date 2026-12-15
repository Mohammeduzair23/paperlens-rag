# PaperLens RAG

PaperLens is an enterprise Retrieval-Augmented Generation (RAG) document assistant built with Spring Boot and Spring AI.

Users can register or log in, upload PDF and text documents, and ask questions that are answered only from the uploaded document context. The backend uses Ollama for chat and embeddings and pgvector for similarity search.

Built for the Axlero Java Development (Spring Boot) internship, Project 2: *High-Level AI - Enterprise RAG Document Assistant*.

## Implemented features

- JWT-based registration and login with BCrypt password hashing
- Stateless Spring Security authorization
- PDF and TXT document upload
- Text extraction and token-based document chunking
- Ollama embeddings stored in PostgreSQL with pgvector
- Similarity-search retrieval with configurable top-k and thresholds
- RAG answers generated strictly from retrieved document chunks
- Direct LLM chat endpoint
- RFC 7807 `ProblemDetail` error responses
- Request validation and Java record DTO responses

## Tech stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5.0 |
| AI | Spring AI 1.0.0 |
| Chat model | Ollama `llama3.2` |
| Embedding model | Ollama `nomic-embed-text` (768 dimensions) |
| Vector store | PostgreSQL 16 + pgvector |
| Relational data | Spring Data JPA / Hibernate |
| Security | Spring Security + JJWT |
| Build | Maven |
| Runtime services | Docker Compose |
| Frontend | Not implemented yet |

## How it works

### Authentication

1. A user registers or logs in.
2. The backend validates the credentials and returns a signed JWT.
3. Protected endpoints require `Authorization: Bearer <token>`.
4. JWT authentication uses a stateless Spring Security session.

### Document ingestion

1. The client uploads a PDF or TXT file.
2. The backend extracts text and splits it into token-based chunks.
3. Ollama creates an embedding for every chunk.
4. pgvector stores the chunks, embeddings, and source filename.

### Retrieval and answer generation

1. The RAG endpoint embeds the user's question.
2. pgvector searches for the nearest relevant chunks.
3. The top chunks are inserted into `rag-prompt.st`.
4. The LLM receives only that retrieved context and must answer from it.
5. If no chunk meets the similarity threshold, the API returns:

   `I couldn't find that in the uploaded documents.`

## Project structure

```text
paperlens-rag/
├── backend/
│   ├── docker-compose.yml
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/paperlens/
│       │   │   ├── config/       Security, JWT, and RAG configuration
│       │   │   ├── controllers/  REST endpoints
│       │   │   ├── dto/          Request and response records
│       │   │   ├── entities/     JPA entities
│       │   │   ├── exceptions/   API error handling
│       │   │   ├── repositories/ Data access
│       │   │   └── services/     Authentication, chat, ingestion, and RAG
│       │   └── resources/
│       │       ├── application.yml
│       │       └── prompts/rag-prompt.st
│       └── test/java/com/paperlens/
└── README.md
```

Requests follow `Controller -> Service -> Repository or VectorStore`. Controllers remain transport-focused, while business rules live in services. JPA entities are not returned directly; API responses use Java records.

## Prerequisites

- Java 21
- Maven
- Docker with Docker Compose
- Ollama

## Local setup

### 1. Start Ollama and pull the models

```bash
ollama serve
ollama pull llama3.2
ollama pull nomic-embed-text
```

Ollama must be available at `http://localhost:11434`.

### 2. Start pgvector

From the repository root:

```bash
cd backend
docker compose up -d
```

The Docker setup creates a persistent `pgdata` volume and exposes PostgreSQL on host port `5433`.

| Setting | Local value |
|---|---|
| Host | `localhost` |
| Port | `5433` |
| Database | `paperlens` |
| Username | `paperlens` |
| Password | `paperlens` |

### 3. Run the backend

```bash
cd backend
mvn spring-boot:run
```

The API starts on `http://localhost:8080`.

For a non-development deployment, set a JWT secret of at least 32 characters:

```bash
JWT_SECRET="replace-with-a-long-random-secret" mvn spring-boot:run
```

On Windows PowerShell:

```powershell
$env:JWT_SECRET="replace-with-a-long-random-secret"
mvn spring-boot:run
```

### 4. Run the tests

```bash
cd backend
mvn test
```

## API

Unless stated otherwise, protected endpoints require:

```text
Authorization: Bearer <token>
```

| Method | Endpoint | Authentication | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register with email and password |
| `POST` | `/api/auth/login` | Public | Log in and receive a JWT |
| `GET` | `/api/chat?q=<question>` | Required | Ask the Ollama chat model directly |
| `POST` | `/api/documents` | Required | Upload a PDF or TXT file |
| `POST` | `/api/rag/ask` | Required | Ask a question against uploaded documents |

### Register

Registration requires a valid email and a password between 8 and 72 characters.

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"me@example.com","password":"password123"}'
```

Response:

```json
{
  "token": "<jwt>"
}
```

### Upload a document

```bash
curl -X POST http://localhost:8080/api/documents \
  -H "Authorization: Bearer <jwt>" \
  -F "file=@policy.pdf"
```

Response:

```json
{
  "filename": "policy.pdf",
  "chunks": 12
}
```

PDF and TXT files are accepted individually. The configured upload limit is 20 MB.

### Ask a RAG question

```bash
curl -X POST http://localhost:8080/api/rag/ask \
  -H "Authorization: Bearer <jwt>" \
  -H "Content-Type: application/json" \
  -d '{"question":"What leave policy applies to remote employees?"}'
```

Response:

```json
{
  "answer": "<generated answer>"
}
```

The question is limited to 1000 characters. Retrieval returns up to 4 chunks with a minimum cosine similarity of `0.5` by default.

### Ask the model directly

```bash
curl "http://localhost:8080/api/chat?q=Explain%20RAG" \
  -H "Authorization: Bearer <jwt>"
```

Response:

```json
{
  "answer": "<generated answer>"
}
```

This endpoint is not restricted to uploaded document context.

## Configuration

Core settings are in `backend/src/main/resources/application.yml`.

| Setting | Default | Purpose |
|---|---|---|
| `app.jwt.expiration-ms` | `3600000` | JWT lifetime: 1 hour |
| `app.rag.top-k` | `4` | Maximum retrieved chunks |
| `app.rag.similarity-threshold` | `0.5` | Minimum cosine similarity |
| `spring.ai.ollama.chat.options.model` | `llama3.2` | Chat model |
| `spring.ai.ollama.embedding.options.model` | `nomic-embed-text` | Embedding model |
| `spring.ai.vectorstore.pgvector.dimensions` | `768` | Embedding dimensions |
| `spring.servlet.multipart.max-file-size` | `20MB` | Maximum uploaded file size |

Set `JWT_SECRET` through the environment to override the development-only JWT secret.

## Error handling

API validation and service failures are returned as RFC 7807 `ProblemDetail` responses where supported.

Typical statuses:

| Status | Example |
|---|---|
| `400` | Unsupported file type, empty document, or invalid request |
| `401` | Missing, invalid, or expired JWT; invalid login credentials |
| `409` | Email already registered |
| `503` | Ollama or another downstream AI service unavailable |

## Current roadmap

| Scope | Status |
|---|---|
| Spring AI, Ollama, and pgvector setup | Done |
| JWT registration and login | Done |
| PDF/TXT extraction, chunking, embedding, and storage | Done |
| Similarity retrieval and document-grounded RAG | Done |
| Unit/controller test coverage | In progress |
| React frontend and chat UI | Planned |
| Swagger/OpenAPI documentation | Planned |
| Source citations and streaming responses | Planned |
| Dockerized backend setup | Planned |

## Commit convention

This repository follows [Conventional Commits](https://www.conventionalcommits.org/), for example `feat:`, `fix:`, `chore:`, `test:`, and `docs:`.
