-- Only people who proved their email or phone number, or came through Google, are in this table.
create table "user" (
  id            uuid primary key default gen_random_uuid(),
  email         varchar unique,
  phone         varchar unique,
  password_hash varchar,
  google_id     varchar unique,
  first_name    varchar not null,
  last_name     varchar,
  status        varchar not null check (status in ('ACTIVE', 'DELETED')),
  verified_at   timestamptz not null,
  deleted_at    timestamptz,
  created_at    timestamptz not null default now(),
  updated_at    timestamptz not null default now(),
  check (status = 'DELETED' or email is not null or phone is not null)
);

-- A code sent by email or WhatsApp. Only its hash is kept.
create table otp_challenge (
  id          uuid primary key default gen_random_uuid(),
  purpose     varchar not null check (purpose in ('SIGN_UP', 'RESET_PASSWORD', 'CHANGE_CONTACT')),
  channel     varchar not null check (channel in ('EMAIL', 'PHONE')),
  destination varchar not null,
  user_id     uuid references "user" (id) on delete cascade,
  code_hash   varchar not null,
  attempts    integer not null default 0,
  expires_at  timestamptz not null,
  used_at     timestamptz,
  created_at  timestamptz not null default now(),
  updated_at  timestamptz not null default now()
);

create index otp_challenge_expires_idx on otp_challenge (expires_at);

-- What someone filled in at sign-up. It becomes a user when the code is entered.
create table sign_up (
  challenge_id  uuid primary key references otp_challenge (id) on delete cascade,
  password_hash varchar not null,
  first_name    varchar not null,
  last_name     varchar,
  created_at    timestamptz not null default now()
);

create table session (
  id                  uuid primary key default gen_random_uuid(),
  user_id             uuid not null references "user" (id) on delete cascade,
  device              varchar,
  refresh_token_hash  varchar not null unique,
  previous_token_hash varchar unique,
  refreshed_at        timestamptz not null default now(),
  expires_at          timestamptz not null,
  revoked_at          timestamptz,
  created_at          timestamptz not null default now(),
  updated_at          timestamptz not null default now()
);

create index session_user_idx on session (user_id);
create index session_expires_idx on session (expires_at);

create table consent (
  id          uuid primary key default gen_random_uuid(),
  user_id     uuid not null references "user" (id) on delete cascade,
  type        varchar not null check (type in ('TERMS', 'DATA_ABROAD')),
  version     varchar not null,
  accepted_at timestamptz not null default now(),
  unique (user_id, type, version)
);
