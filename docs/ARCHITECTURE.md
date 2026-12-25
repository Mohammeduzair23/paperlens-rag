# PaperLens architecture

A document assistant built around a **per-user file library**. Files are uploaded once, embedded once, and can be attached to any number of chats. Each chat answers only from the files attached to it.

## 1. Principles

- **Files and embeddings are independent of chats.** A chat references files; it never owns copies.
- **Retrieval is always scoped**: by user, by chat, and to files that are `READY`.
- **The database enforces the rules** (foreign keys with `ON DELETE CASCADE`), so application bugs cannot leave orphaned chunks or dangling attachments.
- **Slow work happens off the request thread** (embedding), and never inside a database transaction.
- **Layered Spring Boot**: thin controllers, business logic in services, persistence only in repositories, DTOs at the edge (never entities).

## 2. System context

```mermaid
flowchart LR
  UI["React + TypeScript SPA"] -->|"REST, SSE, JWT"| API
  subgraph API["Spring Boot API"]
    C[Controllers] --> S[Services] --> R[Repositories]
    S --> W[Ingestion worker]
  end
  R --> PG[("PostgreSQL + pgvector")]
  W --> PG
  S --> OL["Ollama: chat + embeddings"]
  W --> OL
  S --> FS[("File storage")]
```

## 3. Backend packages (PRD layout)

```
com.paperlens
├── config/        SecurityConfig, CorsConfig, OpenApiConfig, AsyncConfig, *Properties
├── controllers/   AuthController, FileController, ChatController, ChatFileController, MessageController
├── services/      AuthService, JwtService, FileService, IngestionService, ChatService,
│                  MessageService, RetrievalService, RagService, TitleService
│   └── storage/   FileStorage (interface), LocalFileStorage
├── repositories/  UserRepository, FileRepository, ChatRepository, ChatFileRepository,
│                  MessageRepository, FileChunkRepository
├── entities/      User, StoredFile, Chat, ChatFile, FileChunk, Message
├── dto/request/   RegisterRequest, LoginRequest, RenameChatRequest, AskRequest, ...
├── dto/response/  AuthResponse, FileResponse, ChatResponse, MessageResponse, AskResponse, ...
└── exceptions/    GlobalExceptionHandler, NotFoundException, ConflictException, ...
```

`FileStorage` is an interface so the local-disk implementation can be swapped for S3/MinIO without touching services.

## 4. Data model

```mermaid
erDiagram
  users ||--o{ files : owns
  users ||--o{ chats : owns
  chats ||--o{ chat_files : attaches
  files ||--o{ chat_files : "attached via"
  files ||--o{ file_chunks : "split into"
  chats ||--o{ messages : contains
```

| Table | Purpose | Key constraints |
|---|---|---|
| `users` | Accounts | `id` UUID PK, `email` unique, BCrypt `password_hash` |
| `files` | Library entries and metadata | `owner_id` FK; **unique `(owner_id, sha256)`**; `status` in `PENDING, PROCESSING, READY, FAILED`; `storage_key` (UUID-based, never the user's filename) |
| `chats` | Conversations | `owner_id` FK; `title`; `title_source` in `AUTO, USER`; `@Version` for concurrent renames |
| `chat_files` | Which files a chat can see | PK `(chat_id, file_id)`; both FKs `ON DELETE CASCADE`; `attached_at` |
| `file_chunks` | Extracted text and embeddings | `file_id` FK `ON DELETE CASCADE`; `owner_id` (denormalised, defence in depth); `chunk_index`, `page_number`, `content`, `embedding vector(768)`; unique `(file_id, chunk_index)` |
| `messages` | Chat history | `chat_id` FK `ON DELETE CASCADE`; `role` in `USER, ASSISTANT`; `citations` JSONB; `status` in `COMPLETE, STOPPED, FAILED` |

`messages` is an addition to the original five entities: chat history needs somewhere to live.

**Indexes:** `files(owner_id, created_at DESC)`, `chats(owner_id, updated_at DESC)`, `chat_files(file_id)`, `file_chunks(file_id)`, `messages(chat_id, created_at)`, and an HNSW index on `file_chunks.embedding` (`vector_cosine_ops`).

All schema changes go through **Flyway** migrations; `ddl-auto` is set to `validate`.

## 5. The five library rules, and how each is enforced

| Rule | Enforcement |
|---|---|
| 1. Every upload goes to the user's library | `POST /api/files` is the only upload path; the chat UI calls it and then attaches |
| 2. Attach one or many library files to any chat | `PUT /api/chats/{id}/files/{fileId}`, idempotent; service checks that the chat and the file belong to the caller |
| 3. A chat retrieves only from its attached files | Retrieval query joins `chat_files` (see section 7) |
| 4. Detach without deleting | `DELETE /api/chats/{id}/files/{fileId}` removes only the `chat_files` row |
| 5. Deleting a library file removes it from every chat | `DELETE /api/files/{id}` deletes one `files` row; `ON DELETE CASCADE` removes its `chat_files` and `file_chunks`. The stored object is deleted after the transaction commits |

Re-uploading identical content (same SHA-256) returns the existing library entry instead of embedding it again.

## 6. Key flows

### Upload and ingestion
 
```mermaid
sequenceDiagram
  participant UI
  participant FC as FileController
  participant FS as FileService
  participant W as IngestionWorker
  participant OL as Ollama
  participant DB as PostgreSQL
  UI->>FC: POST /api/files (multipart)
  FC->>FS: upload(file, user)
  FS->>FS: validate type, size, and magic bytes, then compute SHA-256
  alt same hash already in library
    FS-->>UI: 200 existing file
  else new file
    FS->>DB: insert files (PENDING)
    FS-->>UI: 202 + file id
    FS--)W: after commit: ingest(fileId)
    W->>OL: embed chunks in batches
    W->>DB: insert file_chunks + status READY (one transaction)
  end
  UI->>FC: GET /api/files/{id} (poll status)
```

Embedding happens before the database transaction opens, so no connection is held during slow model calls. On failure the file becomes `FAILED` with a short error message. On startup, files stuck in `PROCESSING` are reset so they do not hang forever.

### Ask a question (streamed)

```mermaid
sequenceDiagram
  participant UI
  participant MC as MessageController
  participant RS as RagService
  participant RT as RetrievalService
  participant DB as PostgreSQL
  participant OL as Ollama
  UI->>MC: POST /api/chats/{id}/messages/stream
  MC->>RS: stream(chatId, question, user)
  RS->>DB: load chat (owner check), save USER message
  RS->>RT: retrieve(chat, question)
  RT->>OL: embed question
  RT->>DB: vector search through chat_files to file_chunks
  RS->>OL: stream answer (prompt + recent history + chunks)
  RS-->>UI: token events
  RS-->>UI: citations event
  RS->>DB: save ASSISTANT message + citations
```

The first message of a chat also gets an immediate title (its first words); `TitleService` then asks the model for a short title in the background. A rename sets `title_source = USER`, and automatic naming never overwrites it.

## 7. Retrieval

```sql
SELECT c.id, c.content, c.page_number, f.id AS file_id, f.original_name,
       1 - (c.embedding <=> :query) AS similarity
FROM chat_files cf
JOIN files f        ON f.id = cf.file_id AND f.status = 'READY'
JOIN file_chunks c  ON c.file_id = f.id
WHERE cf.chat_id = :chatId
  AND c.owner_id = :userId
ORDER BY c.embedding <=> :query
LIMIT :topK;
```

**Choosing among several files:**
1. Search only files attached to this chat.
2. If the question names a file, search only that file.
3. Otherwise run two searches and merge them: one across all attached files, plus a small one (`topK` 2) restricted to the most recently attached file, so a fresh upload is always checked without hiding the others.
4. The UI shows each attached file as a chip that can be switched off for explicit control.

**pgvector note:** an approximate (HNSW) index combined with a `WHERE` filter can return fewer than `topK` rows. At this scale a sequential scan is fine; for larger data use pgvector 0.8 iterative scans or raise `hnsw.ef_search`.

Conversation history is limited to the last few messages. Follow-up questions are rewritten into standalone questions before retrieval, only when history exists.

## 8. API

| Area | Endpoints |
|---|---|
| Auth | `POST /api/auth/register`, `POST /api/auth/login` |
| Library | `POST /api/files` (202), `GET /api/files` (paged), `GET /api/files/{id}`, `GET /api/files/{id}/content`, `DELETE /api/files/{id}` |
| Chats | `POST /api/chats`, `GET /api/chats` (paged), `PATCH /api/chats/{id}` (rename), `DELETE /api/chats/{id}` |
| Chat files | `GET /api/chats/{id}/files`, `PUT /api/chats/{id}/files/{fileId}`, `DELETE /api/chats/{id}/files/{fileId}` |
| Messages | `GET /api/chats/{id}/messages`, `POST /api/chats/{id}/messages` (structured), `POST /api/chats/{id}/messages/stream` (SSE) |

Other users' resources return **404**, not 403, so ids cannot be probed.

## 9. Consistency and failure handling

- Write operations on chats and attachments are `@Transactional`; reads are `readOnly`.
- File deletion: database rows first (cascade), stored object after commit. If object deletion fails it is logged and retried by a cleanup pass; nothing is searchable meanwhile because retrieval goes through `files`.
- A file deleted while it is still being processed makes the worker's insert fail on the foreign key; the worker treats that as "cancelled".
- The Ollama client has timeouts and a bounded retry; an unreachable model returns 503, not a hang.

## 10. Security

- Stateless JWT; every service method receives the authenticated user and filters by `owner_id`.
- `owner_id` is also stored on chunks and filtered in every search (defence in depth).
- Uploads: extension and size checks, PDF magic-number check, storage keys generated server-side.
- Per-user rate limits on upload and ask endpoints; CORS restricted to the configured origins; Swagger can be switched off in production.
- Logs never contain questions, answers or document text.

## 11. Performance

- Keep the chat model warm (`keep_alive`, warm-up on startup and after ingestion) so the first answer is not slow.
- Batch-insert chunks; index every foreign key and every list ordering.
- Bounded executor for ingestion so a burst of uploads cannot overload Ollama.
- Optional: cache question embeddings.

## 12. Frontend structure

Routes `/chats/:id` and `/library`. A sidebar lists chats with inline rename and delete confirmation. Each chat shows its attached files as chips with status (`PENDING`, `PROCESSING`, `READY`, `FAILED`); the composer's attach control uploads to the library and then attaches. Streaming uses the existing `fetch` SSE reader; file status is polled.

## 13. Decisions and trade-offs

| Decision | Why | Alternative |
|---|---|---|
| Custom `file_chunks` table instead of Spring AI's generic `vector_store` | Real foreign keys and cascades; scoped SQL instead of JSON metadata filters; typed columns | Keep `VectorStore` and filter on metadata, deleting chunks manually |
| Library model (many-to-many) | Embed once, reuse everywhere, clean "delete everywhere" semantics | Files owned by exactly one chat (simpler, duplicates work) |
| SHA-256 dedupe per user | No repeated embedding; cheap re-attach | Allow duplicates |
| In-process async ingestion | No extra infrastructure | Job table or message queue (survives restarts better) |
| Local disk behind `FileStorage` | Works anywhere in development | S3/MinIO |
| Hard delete | Simple, matches "removes availability" | Soft delete with retention |
| Refresh tokens deferred | Not required by the brief | Short-lived access token + httpOnly refresh cookie |

## 14. Delivery plan (about three weeks)

1. **Week 1**: Flyway, UUID users, new entities and repositories, chat CRUD with rename and delete, library list and delete, ownership checks, Testcontainers tests.
2. **Week 2**: async ingestion with statuses, stored originals, scoped fresh-first retrieval, persisted messages, auto titles, keep-alive and warm-up, summaries.
3. **Week 3**: frontend (chat sidebar, library, file chips), CI, final README and demo script.
