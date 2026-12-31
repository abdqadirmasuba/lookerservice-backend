create table entry (
  id           uuid primary key default gen_random_uuid(),
  actor_kind   varchar not null check (actor_kind in ('USER', 'STAFF', 'VISITOR', 'SYSTEM')),
  actor_id     uuid,
  action       varchar not null,
  target_type  varchar not null,
  target_id    varchar not null,
  before_value jsonb,
  after_value  jsonb,
  ip           varchar,
  created_at   timestamptz not null default now()
);

create index entry_target_idx on entry (target_type, target_id, created_at);
create index entry_actor_idx on entry (actor_id, created_at);
create index entry_created_idx on entry (created_at);

-- [jooq ignore start]
create function refuse_change() returns trigger language plpgsql as $$
begin
  raise exception 'audit entries can only be added';
end;
$$;

create trigger entry_is_insert_only
  before update or delete or truncate on entry
  for each statement execute function refuse_change();
-- [jooq ignore stop]
