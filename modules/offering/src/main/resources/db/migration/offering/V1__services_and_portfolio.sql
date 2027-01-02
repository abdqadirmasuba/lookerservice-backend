-- A service from the catalog that a provider sells. Prices are whole Ugandan shillings.
create table provider_service (
  id            uuid primary key default gen_random_uuid(),
  provider_id   uuid not null,
  service_id    uuid not null,
  description   varchar,
  price_type    varchar not null default 'ON_REQUEST' check (price_type in ('FIXED', 'STARTING_FROM', 'RANGE', 'ON_REQUEST')),
  price_from    bigint check (price_from > 0),
  price_to      bigint,
  price_unit    varchar,
  -- False while the owner does not offer it for some time.
  active        boolean not null default true,
  -- Only matters for services that need a trade permit.
  permit_status varchar not null default 'WAITING' check (permit_status in ('WAITING', 'APPROVED', 'REFUSED')),
  -- The text may hold a phone number, so staff should look at it.
  flagged       boolean not null default false,
  created_at    timestamptz not null default now(),
  updated_at    timestamptz not null default now(),
  unique (provider_id, service_id),
  check ((price_type = 'ON_REQUEST') = (price_from is null)),
  check ((price_type = 'RANGE') = (price_to is not null)),
  check (price_to > price_from)
);

create index provider_service_service_idx on provider_service (service_id);

-- Photos and videos of a service, in the order the owner chose.
create table portfolio_item (
  media_id            uuid primary key,
  provider_service_id uuid not null references provider_service (id) on delete cascade,
  caption             varchar,
  sort_order          integer not null,
  created_at          timestamptz not null default now()
);

create index portfolio_item_service_idx on portfolio_item (provider_service_id, sort_order);
