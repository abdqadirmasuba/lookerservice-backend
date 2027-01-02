-- A brand above one or more businesses. The legal name is never shown to the public.
create table company (
  id         uuid primary key default gen_random_uuid(),
  brand_name varchar not null,
  legal_name varchar,
  -- The part of the web address that names it. Given when it is approved, and never changed after that.
  slug       varchar unique,
  about      varchar,
  photo_id   uuid,
  status     varchar not null default 'DRAFT'
             check (status in ('DRAFT', 'IN_REVIEW', 'CHANGES_REQUESTED', 'APPROVED', 'REJECTED')),
  -- The text may hold a phone number, so staff should look at it.
  flagged    boolean not null default false,
  closed_at  timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- An individual or a business.
create table provider (
  id         uuid primary key default gen_random_uuid(),
  company_id uuid references company (id),
  kind       varchar not null check (kind in ('INDIVIDUAL', 'BUSINESS')),
  name       varchar not null,
  slug       varchar unique,
  about      varchar,
  photo_id   uuid,
  status     varchar not null default 'DRAFT'
             check (status in ('DRAFT', 'IN_REVIEW', 'CHANGES_REQUESTED', 'APPROVED', 'REJECTED')),
  flagged    boolean not null default false,
  closed_at  timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (company_id is null or kind = 'BUSINESS')
);

create index provider_company_idx on provider (company_id);
create index provider_status_idx on provider (status, created_at);

-- Why an approved provider is hidden. It is visible again when no hold is left.
create table provider_hold (
  id          uuid primary key default gen_random_uuid(),
  provider_id uuid not null references provider (id) on delete cascade,
  type        varchar not null check (type in ('OWNER_PAUSE', 'UNPAID', 'SUSPENDED')),
  reason      varchar,
  placed_at   timestamptz not null default now(),
  lifted_at   timestamptz
);

-- [jooq ignore start]
create unique index provider_hold_open_idx on provider_hold (provider_id, type) where lifted_at is null;
-- [jooq ignore stop]

create table location (
  provider_id      uuid primary key references provider (id) on delete cascade,
  area_id          uuid not null,
  address          varchar,
  latitude         double precision,
  longitude        double precision,
  travel_radius_km integer not null check (travel_radius_km >= 0),
  created_at       timestamptz not null default now(),
  updated_at       timestamptz not null default now(),
  check ((latitude is null) = (longitude is null))
);

-- One row for each day they work; 1 is Monday. Closing at or before the opening time means the next day.
create table working_hours (
  provider_id    uuid not null references provider (id) on delete cascade,
  weekday        integer not null check (weekday between 1 and 7),
  opens_at       time,
  closes_at      time,
  by_appointment boolean not null,
  primary key (provider_id, weekday),
  check (by_appointment = (opens_at is null) and by_appointment = (closes_at is null))
);

-- The first one of a channel is the one clients get.
create table contact (
  provider_id uuid not null references provider (id) on delete cascade,
  sort_order  integer not null,
  channel     varchar not null,
  value       varchar not null,
  primary key (provider_id, sort_order)
);

-- A new name or place of something that is already approved. It waits here while the old one stays visible.
-- Empty columns stay as they are. Every new request gets a new id, so nobody approves what they did not see.
create table requested_change (
  id           uuid primary key default gen_random_uuid(),
  profile_type varchar not null check (profile_type in ('PROVIDER', 'COMPANY')),
  profile_id   uuid not null,
  name         varchar,
  legal_name   varchar,
  area_id      uuid,
  address      varchar,
  latitude     double precision,
  longitude    double precision,
  created_at   timestamptz not null default now(),
  unique (profile_type, profile_id)
);
