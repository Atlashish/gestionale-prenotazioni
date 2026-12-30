create table product (
    id          bigint generated always as identity primary key,
    name        varchar(80)  not null,
    description varchar(300) not null default '',
    category    varchar(10)  not null check (category in ('CAPELLI', 'BARBA', 'STYLING')),
    packaging   varchar(10)  not null check (packaging in ('BOTTLE', 'JAR', 'TUBE', 'SPRAY')),
    size_label  varchar(20)  not null default '',
    price_cents integer      not null check (price_cents >= 0),
    in_stock    boolean      not null default true,
    active      boolean      not null default true
);
