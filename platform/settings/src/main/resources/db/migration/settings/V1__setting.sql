create table setting (
  key        varchar primary key,
  value      varchar not null,
  updated_by uuid not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);
