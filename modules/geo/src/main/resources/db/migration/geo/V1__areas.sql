-- Places people choose from, in two levels: a district, and the areas inside it.
create table area (
  id         uuid primary key default gen_random_uuid(),
  parent_id  uuid references area (id),
  "level"    varchar not null check ("level" in ('DISTRICT', 'AREA')),
  name       varchar not null,
  centre_lat double precision not null,
  centre_lng double precision not null,
  active     boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (("level" = 'DISTRICT') = (parent_id is null))
);

-- [jooq ignore start]
-- Districts have no parent, and their names must be unique too.
alter table area add unique nulls not distinct (parent_id, name);

-- The launch places. The centres are approximate; staff can correct them in the admin portal.
insert into area ("level", name, centre_lat, centre_lng) values
  ('DISTRICT', 'Kampala', 0.3163, 32.5822),
  ('DISTRICT', 'Wakiso', 0.4044, 32.4594),
  ('DISTRICT', 'Mukono', 0.3533, 32.7553),
  ('DISTRICT', 'Jinja', 0.4390, 33.2040);

insert into area (parent_id, "level", name, centre_lat, centre_lng)
select district.id, 'AREA', place.name, place.lat, place.lng
from (values
  ('Kampala', 'Nakasero', 0.3230, 32.5790),
  ('Kampala', 'Kololo', 0.3280, 32.5960),
  ('Kampala', 'Kamwokya', 0.3410, 32.5890),
  ('Kampala', 'Mulago', 0.3400, 32.5760),
  ('Kampala', 'Wandegeya', 0.3300, 32.5730),
  ('Kampala', 'Makerere', 0.3340, 32.5680),
  ('Kampala', 'Bwaise', 0.3500, 32.5610),
  ('Kampala', 'Kawempe', 0.3790, 32.5570),
  ('Kampala', 'Naguru', 0.3390, 32.6040),
  ('Kampala', 'Nakawa', 0.3310, 32.6150),
  ('Kampala', 'Ntinda', 0.3540, 32.6120),
  ('Kampala', 'Kyambogo', 0.3480, 32.6300),
  ('Kampala', 'Kisaasi', 0.3670, 32.5980),
  ('Kampala', 'Kyanja', 0.3850, 32.6020),
  ('Kampala', 'Bugolobi', 0.3180, 32.6210),
  ('Kampala', 'Mutungo', 0.3160, 32.6420),
  ('Kampala', 'Luzira', 0.3030, 32.6450),
  ('Kampala', 'Nsambya', 0.3000, 32.5860),
  ('Kampala', 'Kabalagala', 0.2980, 32.6010),
  ('Kampala', 'Kansanga', 0.2870, 32.6060),
  ('Kampala', 'Muyenga', 0.2930, 32.6130),
  ('Kampala', 'Ggaba', 0.2580, 32.6370),
  ('Kampala', 'Makindye', 0.2780, 32.5860),
  ('Kampala', 'Katwe', 0.2970, 32.5750),
  ('Kampala', 'Mengo', 0.3020, 32.5600),
  ('Kampala', 'Rubaga', 0.3020, 32.5530),
  ('Kampala', 'Nateete', 0.3010, 32.5320),
  ('Wakiso', 'Wakiso Town', 0.4040, 32.4590),
  ('Wakiso', 'Entebbe', 0.0560, 32.4630),
  ('Wakiso', 'Nansana', 0.3640, 32.5290),
  ('Wakiso', 'Kira', 0.3970, 32.6400),
  ('Wakiso', 'Najjera', 0.3850, 32.6230),
  ('Wakiso', 'Kyaliwajjala', 0.3800, 32.6450),
  ('Wakiso', 'Namugongo', 0.3890, 32.6620),
  ('Wakiso', 'Bweyogerere', 0.3570, 32.6640),
  ('Wakiso', 'Kyengera', 0.2960, 32.5020),
  ('Wakiso', 'Lubowa', 0.2400, 32.5640),
  ('Wakiso', 'Kajjansi', 0.2150, 32.5480),
  ('Wakiso', 'Kasangati', 0.4380, 32.6020),
  ('Wakiso', 'Gayaza', 0.4510, 32.6120),
  ('Wakiso', 'Matugga', 0.4570, 32.5230),
  ('Mukono', 'Mukono Town', 0.3533, 32.7553),
  ('Mukono', 'Seeta', 0.3660, 32.7090),
  ('Mukono', 'Katosi', 0.1550, 32.8010),
  ('Jinja', 'Jinja Town', 0.4390, 33.2040),
  ('Jinja', 'Bugembe', 0.4690, 33.2420),
  ('Jinja', 'Kakira', 0.5040, 33.2900),
  ('Jinja', 'Buwenge', 0.6510, 33.1720)
) as place (district, name, lat, lng)
join area district on district.name = place.district and district."level" = 'DISTRICT';
-- [jooq ignore stop]
