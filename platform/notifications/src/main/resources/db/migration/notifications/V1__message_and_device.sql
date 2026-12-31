-- One row for each message on each channel. For in-app messages the row is the message itself.
create table message (
  id              uuid primary key default gen_random_uuid(),
  channel         varchar not null check (channel in ('EMAIL', 'WHATSAPP', 'PUSH', 'IN_APP')),
  user_id         uuid,
  destination     varchar,
  template        varchar not null,
  title           varchar,
  body            varchar,
  parameters      jsonb,
  status          varchar not null check (status in ('PENDING', 'SENT', 'FAILED')),
  attempts        integer not null default 0,
  next_attempt_at timestamptz,
  last_error      varchar,
  sent_at         timestamptz,
  read_at         timestamptz,
  created_at      timestamptz not null default now(),
  updated_at      timestamptz not null default now(),
  check (case when channel = 'IN_APP' then user_id is not null else destination is not null end)
);

create index message_user_idx on message (user_id, channel, created_at);

-- [jooq ignore start]
create index message_due_idx on message (next_attempt_at) where status = 'PENDING';
-- [jooq ignore stop]

-- The phones a user has the app on, for push notifications.
create table device (
  id         uuid primary key default gen_random_uuid(),
  user_id    uuid not null,
  push_token varchar not null unique,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index device_user_idx on device (user_id);
