-- What we know about each file. The files themselves are in Cloudflare R2.
create table media_file (
  id               uuid primary key,
  uploaded_by      uuid not null,
  kind             varchar not null check (kind in ('PHOTO', 'VIDEO', 'DOCUMENT')),
  status           varchar not null check (status in ('PENDING', 'READY', 'DELETED')),
  storage_key      varchar not null unique,
  content_type     varchar not null,
  size_bytes       bigint not null check (size_bytes > 0),
  width            integer,
  height           integer,
  duration_seconds integer,
  -- What the file belongs to, such as a provider. Empty until another module uses it.
  owner_type       varchar,
  owner_id         uuid,
  created_at       timestamptz not null default now(),
  updated_at       timestamptz not null default now(),
  check ((owner_type is null) = (owner_id is null))
);

create index media_file_owner_idx on media_file (owner_type, owner_id);

-- [jooq ignore start]
-- For the clean-up, which looks only at files nobody uses.
create index media_file_unused_idx on media_file (created_at) where owner_id is null or status = 'DELETED';
-- [jooq ignore stop]
