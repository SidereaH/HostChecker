create table if not exists asn_scan_executions (
    id bigserial primary key,
    asn varchar(64) not null,
    asn_name varchar(255),
    status varchar(32) not null,
    prefix_count integer not null,
    scanned_count integer not null,
    reachable_count integer not null,
    failed_count integer not null,
    started_at timestamp with time zone not null,
    completed_at timestamp with time zone
);

create table if not exists asn_scan_probes (
    id bigserial primary key,
    scan_execution_id bigint not null references asn_scan_executions(id) on delete cascade,
    subnet varchar(128) not null,
    sample_ip varchar(128) not null,
    family varchar(16) not null,
    reachable boolean not null,
    status varchar(32) not null,
    error varchar(256),
    resolve_execution_id bigint,
    observed_asn varchar(64),
    observed_asn_name varchar(255),
    completed_at timestamp with time zone
);

create index if not exists idx_asn_scan_executions_asn on asn_scan_executions(asn);
create index if not exists idx_asn_scan_executions_started_at on asn_scan_executions(started_at desc);
create index if not exists idx_asn_scan_probes_scan_execution on asn_scan_probes(scan_execution_id);
