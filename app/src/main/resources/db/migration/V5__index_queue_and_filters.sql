drop index idx_ticket_created_status;
drop index idx_ticket_priority_createdat;

-- Processing queue: OPEN tickets by highest priority, then oldest
create index idx_ticket_queue
    on ticket (status, priority desc, created_at asc, identifier asc);

-- Timeout job and listing by status
create index idx_ticket_status_created
    on ticket (status, created_at);

-- Listing by user, optionally by status
create index idx_ticket_user_status_created
    on ticket (user_email, status, created_at);

-- Listing and summary by period only
create index idx_ticket_created
    on ticket (created_at);
