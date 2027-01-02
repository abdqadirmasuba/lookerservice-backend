-- Community staff. They have nothing to do with the users of the website and app.
create table staff_user (
  id                   uuid primary key default gen_random_uuid(),
  email                varchar not null unique,
  name                 varchar not null,
  status               varchar not null check (status in ('INVITED', 'ACTIVE', 'SUSPENDED')),
  password_hash        varchar,
  second_factor_secret varchar,
  last_code_step       bigint,
  created_at           timestamptz not null default now(),
  updated_at           timestamptz not null default now(),
  check (status <> 'ACTIVE' or (password_hash is not null and second_factor_secret is not null))
);

-- all_permissions: also has every permission that is added later. Only the super admin role.
create table role (
  id              uuid primary key default gen_random_uuid(),
  name            varchar not null unique,
  all_permissions boolean not null default false,
  created_at      timestamptz not null default now(),
  updated_at      timestamptz not null default now()
);

-- What a role may do. The codes are declared in the code of each module.
create table permission (
  role_id uuid not null references role (id) on delete cascade,
  code    varchar not null,
  primary key (role_id, code)
);

create table staff_role (
  staff_id uuid not null references staff_user (id) on delete cascade,
  role_id  uuid not null references role (id),
  primary key (staff_id, role_id)
);

create index staff_role_role_idx on staff_role (role_id);

-- Links sent by email. Only the hash of the token in the link is kept.
create table email_link (
  id         uuid primary key default gen_random_uuid(),
  staff_id   uuid not null references staff_user (id) on delete cascade,
  purpose    varchar not null check (purpose in ('INVITATION', 'RESET_PASSWORD')),
  token_hash varchar not null unique,
  expires_at timestamptz not null,
  created_at timestamptz not null default now()
);

create index email_link_staff_idx on email_link (staff_id);

-- The password was right; the second factor is still needed.
create table sign_in (
  id         uuid primary key default gen_random_uuid(),
  staff_id   uuid not null references staff_user (id) on delete cascade,
  expires_at timestamptz not null,
  created_at timestamptz not null default now()
);

create index sign_in_staff_idx on sign_in (staff_id);

-- Each works once in place of the second factor, for someone who lost their phone.
create table recovery_code (
  staff_id  uuid not null references staff_user (id) on delete cascade,
  code_hash varchar not null,
  primary key (staff_id, code_hash)
);

create table session (
  id                  uuid primary key default gen_random_uuid(),
  staff_id            uuid not null references staff_user (id) on delete cascade,
  refresh_token_hash  varchar not null unique,
  previous_token_hash varchar unique,
  refreshed_at        timestamptz not null default now(),
  expires_at          timestamptz not null,
  revoked_at          timestamptz,
  created_at          timestamptz not null default now(),
  updated_at          timestamptz not null default now()
);

create index session_staff_idx on session (staff_id);

-- [jooq ignore start]
insert into role (name, all_permissions) values
  ('Super admin', true),
  ('Reviewer', false),
  ('Field officer', false),
  ('Finance officer', false);
-- [jooq ignore stop]
