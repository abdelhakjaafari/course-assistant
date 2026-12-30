create extension if not exists vector;

create table course (
    id         uuid primary key,
    title      varchar(200) not null,
    pages      int          not null,
    created_at timestamptz  not null
);

-- The table used by Spring AI. The course id and page number are in the metadata.
create table vector_store (
    id        uuid primary key,
    content   text,
    metadata  json,
    embedding vector(1024)
);
create index vector_store_embedding on vector_store using hnsw (embedding vector_cosine_ops);
