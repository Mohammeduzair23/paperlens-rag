# PaperLens RAG

PaperLens is a full-stack Retrieval-Augmented Generation (RAG) document assistant built with Spring Boot, Spring AI, React, Ollama, and PostgreSQL with pgvector.
 
Users can register or log in, upload PDF or TXT documents, chat with the document library, and receive answers that include source filenames and PDF page citations. Answers are generated only from relevant document chunks retrieved by the vector database.

Built for the Axlero Java Development (Spring Boot) internship, Project 2: *High-Level AI - Enterprise RAG Document Assistant*.

## Implemented features

- React and TypeScript workspace with authentication, document upload, chat, and responsive layouts
- JWT registration and login with BCrypt password hashing
- Stateless Spring Security authorization
- Drag-and-drop PDF and TXT document upload
- PDF page-aware text extraction and TXT extraction
- Token-based document chunking
- Ollama `nomic-embed-text` embeddings stored in pgvector
- Replacement of existing chunks when a file with the same name is re-uploaded
- Similarity-search retrieval with configurable top-k and threshold
- Structured RAG answers with filename/page citations
- Server-Sent Events streaming answers with a stop-generation control
- Direct LLM chat endpoint
- Dark and light themes
- Swagger/OpenAPI documentation
- CORS configuration
- RFC 7807 `ProblemDetail` error responses
- Request validation and Java record DTOs

## Tech stack

| Area | Technology |
|---|---|
| Language | Java 21 and TypeScript |
| Backend framework | Spring Boot 3.5.0 |
| Frontend framework | React 19 + Vite |
| Styling | Tailwind CSS 4 |
| AI framework | Spring AI 1.0.0 |
| Chat model | Ollama `llama3.2` |
| Embedding model | Ollama `nomic-embed-text` |
| Vector store | PostgreSQL 16 + pgvector |
| Relational data | Spring Data JPA / Hibernate |
| Security | Spring Security + JJWT |
| API documentation | SpringDoc OpenAPI / Swagger UI |
| Streaming | Server-Sent Events |
| Build tools | Maven and npm |

## Architecture

```text
User
  |
  v
File Library
  |
  v
Document Processing
  |
  +--> Text Extraction
  |
  +--> Chunking
  |
  +--> Embedding Generation
  |
  v
Vector Database
  |
  v
Chat
  |
  +--> Select/Attach Files
  |
  v
Retriever
  |
  v
Relevant Context
  |
  v
LLM
  |
  v
Answer with Citations
```

### Processing flow

1. The React file library sends a PDF or TXT to the Spring Boot backend.
2. The PDF or text reader extracts document content.
3. `TokenTextSplitter` transforms the content into searchable chunks.
4. Ollama `nomic-embed-text` generates vectors for each chunk.
5. PostgreSQL pgvector stores the vectors and source metadata.
6. The chat interface sends a question to the backend.
7. The retriever embeds the question and finds relevant chunks.
8. The retrieved chunks are added to the RAG prompt as the only source context.
9. Ollama `llama3.2` generates a plain-text or structured answer.
10. The backend returns the answer together with validated source citations.

The current chat searches the uploaded document library. The separate file-selection or per-chat attachment filter shown in the architecture is a planned enhancement.

## Project structure

```text
paperlens-rag/
├── backend/
│   ├── docker-compose.yml
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/paperlens/
│       │   ├── config/       CORS, JWT, security, RAG, and OpenAPI
│       │   ├── controllers/  Authentication, chat, documents, and RAG
│       │   ├── dto/          Request and response records
│       │   ├── entities/     JPA entities
│       │   ├── exceptions/   RFC 7807 error handling
│       │   ├── repositories/ User data access
│       │   └── services/     Auth, retrieval, ingestion, streaming, and RAG
│       └── test/java/com/paperlens/
├── frontend/
│   ├── src/
│   │   ├── api/             Axios, fetch streaming, and API errors
│   │   ├── auth/            JWT session and authentication state
│   │   ├── components/      Workspace, chat, documents, and auth UI
│   │   ├── hooks/           Chat and theme state
│   │   └── types/           Shared frontend API types
│   └── package.json
└── README.md
```

## Prerequisites

- Java 21
- Maven
- Node.js and npm
- Docker with Docker Compose
- Ollama

## Local setup

### 1. Start Ollama

```bash
ollama serve
ollama pull llama3.2
ollama pull nomic-embed-text
```

Ollama must be available at `http://localhost:11434`.

### 2. Start pgvector

```bash
cd backend
docker compose up -d
```

PostgreSQL is available on host port `5433`.

| Setting | Local value |
|---|---|
| Host | `localhost` |
| Port | `5433` |
| Database | `paperlens` |
| Username | `paperlens` |
| Password | `paperlens` |

### 3. Configure and run the backend

Set the required environment variables before starting Spring Boot:

```powershell
$env:JWT_SECRET="replace-with-a-long-random-secret-of-at-least-32-characters"
$env:CORS_ALLOWED_ORIGINS="http://localhost:5173"
cd backend
mvn spring-boot:run
```

The backend is available at `http://localhost:8080`.

Swagger UI is enabled by default:

```text
http://localhost:8080/swagger-ui.html
```

Set `SWAGGER_ENABLED=false` to disable Swagger and the generated API specification in a production environment.

### 4. Run the frontend

```bash
cd frontend
npm install
npm run dev
```

The React application is available at `http://localhost:5173`.

The frontend uses `http://localhost:8080` by default. Override it with a Vite environment variable:

```text
VITE_API_BASE_URL=http://localhost:8080
```

### 5. Run the tests

```bash
cd backend
mvn test
```

Frontend build and lint checks:

```bash
cd frontend
npm run build
npm run lint
```

## API

Public endpoints:

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/auth/register` | Register with a valid email and 8-72 character password |
| `POST` | `/api/auth/login` | Log in and receive a JWT |

Protected endpoints require:

```text
Authorization: Bearer <token>
```

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/chat?q=<question>` | Ask the Ollama chat model directly |
| `POST` | `/api/documents` | Upload a PDF or TXT file |
| `POST` | `/api/rag/ask` | Get a structured RAG answer with citations |
| `POST` | `/api/rag/ask/stream` | Stream a RAG answer as Server-Sent Events |

### Register

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"me@example.com","password":"password123"}'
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

The configured upload limit is 20 MB. Re-uploading the same filename replaces the file's previous chunks.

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
  "answer": "<generated answer>",
  "citations": ["policy.pdf, page 3"]
}
```

If no relevant chunk meets the similarity threshold, the API responds with:

```json
{
  "answer": "I couldn't find that in the uploaded documents.",
  "citations": []
}
```

Questions are limited to 1000 characters.

## Configuration

Backend settings are in `backend/src/main/resources/application.yml`.

| Setting | Default | Purpose |
|---|---|---|
| `JWT_SECRET` | Required | JWT signing secret; use at least 32 characters |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` in code property default | Browser origins allowed to call the API |
| `SWAGGER_ENABLED` | `true` | Enables Swagger UI and OpenAPI JSON |
| `app.jwt.expiration-ms` | `3600000` | JWT lifetime: 1 hour |
| `app.rag.top-k` | `4` | Maximum retrieved chunks |
| `app.rag.similarity-threshold` | `0.5` | Minimum cosine similarity |
| `spring.ai.ollama.chat.options.model` | `llama3.2` | Chat model |
| `spring.ai.ollama.embedding.options.model` | `nomic-embed-text` | Embedding model |
| `spring.ai.vectorstore.pgvector.dimensions` | `768` | Embedding dimensions |
| `spring.servlet.multipart.max-file-size` | `20MB` | Maximum upload size |

The backend also uses virtual threads, bounded Ollama retries, HTTP client timeouts, and a five-minute MVC async request timeout for streaming responses.

## Error handling

Typical statuses:

| Status | Example |
|---|---|
| `400` | Unsupported or unreadable file, empty document, or invalid request |
| `401` | Missing, invalid, or expired JWT; invalid login credentials |
| `409` | Email already registered |
| `503` | Ollama or another downstream AI service unavailable |

## Current roadmap

| Scope | Status |
|---|---|
| Spring AI, Ollama, and pgvector setup | Done |
| JWT registration and login | Done |
| PDF/TXT extraction, chunking, embedding, and replacement | Done |
| Similarity retrieval and document-grounded RAG | Done |
| Structured answers and validated citations | Done |
| Streaming answers and stop-generation control | Done |
| React frontend, authentication, upload, and chat UI | Done |
| Swagger/OpenAPI documentation | Done |
| Unit and controller test coverage | In progress |
| Select or attach specific files to a chat | Planned |
| Document listing and deletion API | Planned |
| Dockerized backend setup | Planned |

## Commit convention

This repository follows [Conventional Commits](https://www.conventionalcommits.org/), for example `feat:`, `fix:`, `chore:`, `test:`, and `docs:`.
