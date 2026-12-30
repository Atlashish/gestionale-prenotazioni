create extension if not exists btree_gist;

create table staff_member (
    id         bigint generated always as identity primary key,
    name       varchar(80)  not null,
    job_title  varchar(80)  not null default '',
    color      varchar(7)   not null,
    active     boolean      not null default true
);

create table service_offering (
    id               bigint generated always as identity primary key,
    name             varchar(80)  not null,
    description      varchar(300) not null default '',
    duration_minutes integer      not null check (duration_minutes between 5 and 480),
    price_cents      integer      not null check (price_cents >= 0),
    active           boolean      not null default true
);

create table staff_service (
    staff_id   bigint not null references staff_member (id),
    service_id bigint not null references service_offering (id),
    primary key (staff_id, service_id)
);

create table working_hours (
    id          bigint generated always as identity primary key,
    staff_id    bigint  not null references staff_member (id),
    day_of_week integer not null check (day_of_week between 1 and 7),
    start_time  time    not null,
    end_time    time    not null,
    check (start_time < end_time)
);
create index working_hours_staff on working_hours (staff_id);

-- staff_id nullo = chiusura di tutto il salone
create table time_off (
    id        bigint generated always as identity primary key,
    staff_id  bigint references staff_member (id),
    starts_at timestamp    not null,
    ends_at   timestamp    not null,
    reason    varchar(120) not null default '',
    check (starts_at < ends_at)
);

create table app_user (
    id            bigint generated always as identity primary key,
    email         varchar(160) not null unique,
    password_hash varchar(100) not null,
    role          varchar(10)  not null check (role in ('ADMIN', 'STAFF')),
    staff_id      bigint references staff_member (id),
    check (role = 'ADMIN' or staff_id is not null)
);

create table booking (
    id               bigint generated always as identity primary key,
    token            uuid         not null unique,
    service_id       bigint       not null references service_offering (id),
    staff_id         bigint       not null references staff_member (id),
    starts_at        timestamp    not null,
    ends_at          timestamp    not null,
    price_cents      integer      not null,
    status           varchar(10)  not null check (status in ('CONFIRMED', 'COMPLETED', 'CANCELLED', 'NO_SHOW')),
    customer_name    varchar(120) not null,
    customer_email   varchar(160),
    customer_phone   varchar(30)  not null,
    notes            varchar(500) not null default '',
    created_at       timestamp    not null,
    reminder_sent_at timestamp,
    check (starts_at < ends_at),
    -- Ultima difesa contro le doppie prenotazioni: anche se due clienti
    -- confermano nello stesso istante, il database ne accetta una sola.
    constraint booking_no_overlap exclude using gist (
        staff_id with =,
        tsrange(starts_at, ends_at) with &&
    ) where (status <> 'CANCELLED')
);
create index booking_starts_at on booking (starts_at);
