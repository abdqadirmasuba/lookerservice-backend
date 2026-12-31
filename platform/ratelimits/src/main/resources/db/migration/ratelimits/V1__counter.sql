create table counter (
  limit_name varchar not null,
  subject    varchar not null,
  hits       integer not null,
  ends_at    timestamptz not null,
  primary key (limit_name, subject)
);

create index counter_ends_idx on counter (ends_at);
