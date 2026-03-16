create table if not exists resolve_executions (
    id bigserial primary key,
    executed_at timestamp with time zone not null,
    request_group varchar(32) not null,
    ip_v4_only boolean not null,
    ip_v6_only boolean not null,
    timeout_seconds integer not null,
    request_ipv4 varchar(128),
    request_ipv6 varchar(128),
    resolved_ipv4 varchar(128),
    resolved_ipv6 varchar(128),
    asn varchar(64),
    asn_name varchar(255),
    proxy varchar(128),
    network_interface varchar(128),
    include_stats boolean not null,
    include_asn boolean not null,
    include_raw boolean not null,
    degraded boolean not null
);

create table if not exists asn_subnets (
    id bigserial primary key,
    asn varchar(64) not null,
    asn_name varchar(255) not null,
    subnet varchar(128) not null,
    family varchar(16) not null,
    observation_count bigint not null,
    first_seen_at timestamp with time zone not null,
    last_seen_at timestamp with time zone not null
);

create table if not exists ip_observations (
    id bigserial primary key,
    asn_subnet_id bigint not null references asn_subnets(id) on delete cascade,
    resolve_execution_id bigint not null references resolve_executions(id) on delete cascade,
    ip varchar(128) not null,
    subnet varchar(128) not null,
    family varchar(16) not null,
    resolved_at timestamp with time zone not null,
    request_group varchar(512),
    proxy varchar(128),
    network_interface varchar(128)
);

create table if not exists provider_observations (
    id bigserial primary key,
    observation_id bigint not null references ip_observations(id) on delete cascade,
    service varchar(128) not null,
    group_name varchar(32) not null,
    country_code varchar(16),
    status varchar(32) not null,
    error varchar(256)
);

create table if not exists asn_subnet_country_stats (
    id bigserial primary key,
    asn_subnet_id bigint not null references asn_subnets(id) on delete cascade,
    country_code varchar(8) not null,
    country_name varchar(255) not null,
    hit_count bigint not null
);

create index if not exists idx_asn_subnets_asn on asn_subnets(asn);
create index if not exists idx_asn_subnets_subnet on asn_subnets(subnet);
create index if not exists idx_ip_observations_subnet on ip_observations(subnet);
create index if not exists idx_ip_observations_resolve_execution on ip_observations(resolve_execution_id);
create index if not exists idx_resolve_executions_executed_at on resolve_executions(executed_at desc);
