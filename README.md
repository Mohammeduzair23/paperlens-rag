# PaperLens RAG

An enterprise **Retrieval-Augmented Generation (RAG) document assistant**. Upload PDF/text documents, they are split into chunks and embedded into a vector database, and users can then ask questions that are answered **only** from those documents.

Built for the Axlero Java Development (Spring Boot) internship, Project 2: *High-Level AI – Enterprise RAG Document Assistant*.

## Tech stack

| Area | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.5 |
| AI | Spring AI 1.0 (`ChatClient`, `VectorStore`, `TokenTextSplitter`, PDF reader) |
| LLM + embeddings | Ollama (`llama3.2` chat, `nomic-embed-text` embeddings) |
| Vector database | PostgreSQL + pgvector (Docker) |
| Relational data | Spring Data JPA (Hibernate) |
| Security | Spring Security + JWT (stateless) |
| Build | Maven |
| Frontend | React (planned) |

## Project structure

```
paperlens-rag/
├── backend/            Spring Boot application
│   ├── docker-compose.yml
│   └── src/main/java/com/paperlens/
│       ├── config/         SecurityConfig, JwtAuthFilter
│       ├── controllers/    REST controllers (HTTP only, no business logic)
│       ├── services/       Business logic (auth, JWT, ingestion, chat)
│       ├── repositories/   Spring Data JPA repositories
│       ├── entities/       JPA entities
│       ├── dto/            Java Records returned to / received from the client
│       └── exceptions/     Global exception handling (RFC 7807 ProblemDetail)
└── frontend/           React app (added in a later phase)
```

### Layered architecture and DTOs

Requests flow `Controller -> Service -> Repository / VectorStore`. Controllers only translate HTTP to DTOs and call a service; all rules live in services; only repositories touch the database. Controllers never return JPA entities: every response is a Java `record` in `dto/` (for example `AuthResponse`, `UploadResponse`), so the API shape is independent of the database schema. Errors are returned by `GlobalExceptionHandler` as RFC 7807 `ProblemDetail`.

## Getting started

### Prerequisites

- Java 21 and Maven
- Docker
- [Ollama](https://ollama.com)

### 1. Pull the models

```bash
ollama pull llama3.2
ollama pull nomic-embed-text
```

### 2. Start the vector database

```bash
cd backend
docker compose up -d
```

Local development credentials (from `docker-compose.yml` and `application.yml`):

| Setting | Value |
|---|---|
| Host / port | `localhost:5433` |
| Database | `paperlens` |
| User / password | `paperlens` / `paperlens` |

### 3. Run the backend

```bash
cd backend
mvn spring-boot:run
```

The API is on `http://localhost:8080`. Set `JWT_SECRET` (32+ characters) to override the development secret.

### 4. Run the tests

```bash
cd backend
mvn test
```

## API

All endpoints except `/api/auth/**` need the header `Authorization: Bearer <token>`.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Create an account, returns `{ "token": "..." }` |
| POST | `/api/auth/login` | Log in, returns `{ "token": "..." }` |
| GET | `/api/chat?q=...` | Ask the LLM directly (no documents yet) |
| POST | `/api/documents` | Upload a `.pdf` or `.txt` (multipart field `file`); returns `{ "filename", "chunks" }` |

Example:

```bash
TOKEN=$(curl -s -X POST localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"me@test.com","password":"password123"}' | sed 's/.*"token":"\([^"]*\)".*/\1/')

curl -X POST localhost:8080/api/documents -H "Authorization: Bearer $TOKEN" -F "file=@policy.pdf"
```

## Roadmap

| Phase | Scope | Status |
|---|---|---|
| 1 | Spring AI + pgvector setup, `ChatClient` endpoint | Done |
| 1b | JWT authentication | Done |
| 2 | ETL: upload, chunk, embed, store | Done |
| 3 | RAG: similarity search + `PromptTemplate`, answers only from documents | Planned |
| 4 | Structured output (Java Record), React streaming chat UI, Swagger/OpenAPI | Planned |

## Commit convention

This repository follows [Conventional Commits](https://www.conventionalcommits.org/) (`feat:`, `fix:`, `chore:`, `test:`, `docs:`) with small, daily commits.
