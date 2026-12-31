-- AI & ML: workloads and per-user allocations (PostgreSQL)

create table ai_workloads (
    id              varchar(64)  primary key,
    organization_id varchar(64)  not null,
    created_by      varchar(255) not null,
    assigned_to     varchar(255),
    name            varchar(120) not null,
    type            varchar(20)  not null check (type in ('TRAINING', 'INFERENCE', 'NOTEBOOK')),
    model           varchar(120) not null,
    framework       varchar(120) not null,
    vcpu            integer      not null check (vcpu >= 0),
    memory_gb       integer      not null check (memory_gb >= 0),
    gpu             integer      not null default 0 check (gpu >= 0),
    status          varchar(20)  not null
                    check (status in ('RUNNING', 'COMPLETED', 'QUEUED', 'FAILED', 'STOPPED')),
    endpoint_url    varchar(500),
    updated_at      timestamp with time zone not null default current_timestamp
);

create index idx_ai_workloads_org_creator  on ai_workloads (organization_id, created_by);
create index idx_ai_workloads_org_assignee on ai_workloads (organization_id, assigned_to);

create table ai_allocations (
    id              varchar(64)  primary key,
    organization_id varchar(64)  not null,
    user_id         varchar(255) not null,
    vcpu_limit      integer      not null check (vcpu_limit >= 0),
    memory_gb_limit integer      not null check (memory_gb_limit >= 0),
    gpu_limit       integer      not null default 0 check (gpu_limit >= 0),
    constraint uq_ai_allocations_org_user unique (organization_id, user_id)
);