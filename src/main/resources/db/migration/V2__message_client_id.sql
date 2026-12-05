-- Made by [MR Ferry™] on Desember 2026

alter table messages add column client_id varchar(64);
update messages set client_id = id;
alter table messages alter column client_id set not null;
alter table messages add constraint uk_messages_sender_client unique (sender_id, client_id);
