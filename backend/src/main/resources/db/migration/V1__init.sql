-- PaperLens schema: per-user file library, chats, chat/file attachments, chunks and messages.
-- Every foreign key cascades, so deleting a file or chat can never leave orphaned rows.

CREATE EXTENSION IF NOT EXISTS vector;

CREATE TABLE users (
    id            uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    email         varchar(254) NOT NULL,
    password_hash varchar(72)  NOT NULL,
    created_at    timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT uq_users_email UNIQUE (email)
);

CREATE TABLE files (
    id            uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id      uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    original_name varchar(255) NOT NULL,
    content_type  varchar(100) NOT NULL,
    size_bytes    bigint       NOT NULL CHECK (size_bytes >= 0),
    sha256        varchar(64)  NOT NULL,
    storage_key   varchar(255) NOT NULL,
    status        varchar(20)  NOT NULL CHECK (status IN ('PENDING', 'PROCESSING', 'READY', 'FAILED')),
    error_message varchar(500),
    chunk_count   integer      NOT NULL DEFAULT 0 CHECK (chunk_count >= 0),
    summary       text,
    created_at    timestamptz  NOT NULL DEFAULT now(),
    updated_at    timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT uq_files_owner_sha256 UNIQUE (owner_id, sha256)
);
CREATE INDEX idx_files_owner_created ON files (owner_id, created_at DESC);

CREATE TABLE chats (
    id           uuid         PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id     uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title        varchar(120) NOT NULL,
    title_source varchar(10)  NOT NULL DEFAULT 'AUTO' CHECK (title_source IN ('AUTO', 'USER')),
    version      bigint       NOT NULL DEFAULT 0,
    created_at   timestamptz  NOT NULL DEFAULT now(),
    updated_at   timestamptz  NOT NULL DEFAULT now()
);
CREATE INDEX idx_chats_owner_updated ON chats (owner_id, updated_at DESC);

CREATE TABLE chat_files (
    chat_id     uuid        NOT NULL REFERENCES chats (id) ON DELETE CASCADE,
    file_id     uuid        NOT NULL REFERENCES files (id) ON DELETE CASCADE,
    attached_at timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (chat_id, file_id)
);
CREATE INDEX idx_chat_files_file ON chat_files (file_id);

CREATE TABLE file_chunks (
    id          uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    file_id     uuid        NOT NULL REFERENCES files (id) ON DELETE CASCADE,
    owner_id    uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE, -- repeated on purpose: every search filters on it
    chunk_index integer     NOT NULL,
    page_number integer,
    content     text        NOT NULL,
    embedding   vector(768) NOT NULL,
    CONSTRAINT uq_file_chunks_file_index UNIQUE (file_id, chunk_index)
);
CREATE INDEX idx_file_chunks_embedding ON file_chunks USING hnsw (embedding vector_cosine_ops);

CREATE TABLE messages (
    id         uuid        PRIMARY KEY DEFAULT gen_random_uuid(),
    chat_id    uuid        NOT NULL REFERENCES chats (id) ON DELETE CASCADE,
    role       varchar(10) NOT NULL CHECK (role IN ('USER', 'ASSISTANT')),
    content    text        NOT NULL,
    citations  jsonb       NOT NULL DEFAULT '[]'::jsonb,
    status     varchar(10) NOT NULL CHECK (status IN ('COMPLETE', 'STOPPED', 'FAILED')),
    created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX idx_messages_chat_created ON messages (chat_id, created_at);
