-- Made by [MR Ferry™] on Desember 2026

alter table messages add column kind varchar(10) not null default 'TEXT';
alter table room_members add column last_read_message_id varchar(26);
