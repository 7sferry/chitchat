-- Made by [MR Ferry™] on Desember 2026

alter table rooms add column join_approval boolean not null default false;
alter table rooms add column deleted_at timestamptz;

alter table room_members add column role varchar(12) not null default 'MEMBER';
update room_members m set role = 'SUPER_ADMIN' from rooms r where r.id = m.room_id and r.owner_id = m.user_id;

create table join_requests
(
	id           varchar(26) not null primary key,
	room_id      varchar(26) not null references rooms (id),
	user_id      varchar(26) not null references users (id),
	requested_at timestamptz not null,
	constraint uk_join_requests_room_user unique (room_id, user_id)
);

create index ix_join_requests_user_id on join_requests (user_id);
