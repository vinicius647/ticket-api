create index idx_ticket_created_status
    on ticket(created_at, status);

create index idx_ticket_priority_createdat
    on ticket(priority desc, created_at desc);

