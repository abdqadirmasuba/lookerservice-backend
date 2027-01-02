-- Who manages which provider or company.
create table manager (
  id           uuid primary key default gen_random_uuid(),
  user_id      uuid not null,
  profile_type varchar not null check (profile_type in ('PROVIDER', 'COMPANY')),
  profile_id   uuid not null,
  role         varchar not null check (role in ('OWNER', 'MANAGER')),
  -- Empty while the person still has this role.
  ended_at     timestamptz,
  created_at   timestamptz not null default now(),
  updated_at   timestamptz not null default now()
);

-- [jooq ignore start]
-- Everyone owns at most one, and each has at most one owner.
create unique index manager_one_owned_idx on manager (user_id) where role = 'OWNER' and ended_at is null;
create unique index manager_one_owner_idx on manager (profile_type, profile_id) where role = 'OWNER' and ended_at is null;
create unique index manager_once_idx on manager (profile_type, profile_id, user_id) where ended_at is null;
-- [jooq ignore stop]
