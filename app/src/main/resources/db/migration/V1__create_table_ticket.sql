create table ticket
(
    identifier  bigserial primary key,
    name  varchar(100) not null,
    user_email varchar(150) not null,
    description text not null,
    status varchar(20) not null,
    created_at timestamp not null default current_timestamp,
    completed_at timestamp null,
    priority integer not null default 0,
    version bigint
);
