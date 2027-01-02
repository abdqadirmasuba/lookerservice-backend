create table service_group (
  id         uuid primary key default gen_random_uuid(),
  name       varchar not null unique,
  slug       varchar not null unique,
  icon       varchar not null,
  sort_order integer not null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

-- Services are never deleted, because other modules refer to them. A merged service names the one that replaced it.
create table service (
  id              uuid primary key default gen_random_uuid(),
  group_id        uuid not null references service_group (id),
  name            varchar not null,
  slug            varchar not null unique,
  permit_required boolean not null default false,
  active          boolean not null default true,
  merged_into_id  uuid references service (id),
  created_at      timestamptz not null default now(),
  updated_at      timestamptz not null default now(),
  unique (group_id, name),
  check (merged_into_id is null or not active)
);

-- Other words people use for a service, for search.
create table service_synonym (
  service_id uuid not null references service (id) on delete cascade,
  term       varchar not null,
  language   varchar not null,
  primary key (service_id, term)
);

-- Asked for by a provider. service_id is the service it became, or was merged into.
create table service_suggestion (
  id          uuid primary key default gen_random_uuid(),
  provider_id uuid not null,
  name        varchar not null,
  status      varchar not null check (status in ('PENDING', 'APPROVED', 'MERGED', 'REJECTED')),
  service_id  uuid references service (id),
  created_at  timestamptz not null default now(),
  updated_at  timestamptz not null default now(),
  check ((status in ('APPROVED', 'MERGED')) = (service_id is not null))
);

create index service_suggestion_status_idx on service_suggestion (status, created_at);

-- The four groups for launch.
-- [jooq ignore start]
insert into service_group (name, slug, icon, sort_order) values
  ('Plumbing', 'plumbing', 'plumbing', 10),
  ('Electronics repair', 'electronics-repair', 'electronics', 20),
  ('Transport and deliveries', 'transport-and-deliveries', 'transport', 30),
  ('Mechanics', 'mechanics', 'mechanics', 40);

insert into service (group_id, name, slug)
select service_group.id, item.name, item.slug
from (values
  ('plumbing', 'Leak repair', 'leak-repair'),
  ('plumbing', 'Blocked drains', 'blocked-drains'),
  ('plumbing', 'Toilet and sink installation', 'toilet-and-sink-installation'),
  ('plumbing', 'Water tank and pump installation', 'water-tank-and-pump-installation'),
  ('plumbing', 'Water heater installation', 'water-heater-installation'),
  ('plumbing', 'Pipework for new buildings', 'pipework-for-new-buildings'),
  ('electronics-repair', 'Phone repair', 'phone-repair'),
  ('electronics-repair', 'Computer and laptop repair', 'computer-and-laptop-repair'),
  ('electronics-repair', 'TV repair', 'tv-repair'),
  ('electronics-repair', 'Fridge and freezer repair', 'fridge-and-freezer-repair'),
  ('electronics-repair', 'Washing machine repair', 'washing-machine-repair'),
  ('electronics-repair', 'Radio and speaker repair', 'radio-and-speaker-repair'),
  ('transport-and-deliveries', 'Boda boda rides', 'boda-boda-rides'),
  ('transport-and-deliveries', 'Parcel delivery', 'parcel-delivery'),
  ('transport-and-deliveries', 'House moving', 'house-moving'),
  ('transport-and-deliveries', 'Truck hire', 'truck-hire'),
  ('transport-and-deliveries', 'Car hire with driver', 'car-hire-with-driver'),
  ('mechanics', 'Car repair', 'car-repair'),
  ('mechanics', 'Motorcycle repair', 'motorcycle-repair'),
  ('mechanics', 'Tyres and punctures', 'tyres-and-punctures'),
  ('mechanics', 'Car electrical repair', 'car-electrical-repair'),
  ('mechanics', 'Panel beating and spraying', 'panel-beating-and-spraying'),
  ('mechanics', 'Towing and roadside help', 'towing-and-roadside-help')
) as item (group_slug, name, slug)
join service_group on service_group.slug = item.group_slug;

insert into service_synonym (service_id, term, language)
select service.id, item.term, 'en'
from (values
  ('leak-repair', 'burst pipe'),
  ('leak-repair', 'leaking tap'),
  ('blocked-drains', 'blocked toilet'),
  ('blocked-drains', 'unclogging'),
  ('water-heater-installation', 'geyser'),
  ('phone-repair', 'screen replacement'),
  ('tv-repair', 'television'),
  ('fridge-and-freezer-repair', 'refrigerator'),
  ('boda-boda-rides', 'motorcycle taxi'),
  ('parcel-delivery', 'courier'),
  ('house-moving', 'relocation'),
  ('truck-hire', 'lorry'),
  ('car-repair', 'garage'),
  ('motorcycle-repair', 'boda repair'),
  ('tyres-and-punctures', 'flat tyre'),
  ('towing-and-roadside-help', 'breakdown')
) as item (slug, term)
join service on service.slug = item.slug;
-- [jooq ignore stop]
