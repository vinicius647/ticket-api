update ticket set status = 'CANCELED' where status = 'CANCELLED';
update ticket set status = 'TIMED_OUT' where status = 'TIME_OUT';
update ticket set version = 0 where version is null;
