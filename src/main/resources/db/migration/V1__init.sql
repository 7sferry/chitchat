-- Made by [MR Ferry™] on Desember 2026

create table users
(
	id           varchar(26)  not null primary key,
	username     varchar(30)  not null,
	display_name varchar(50)  not null,
	password     varchar(255) not null,
	version      integer      not null default 0,
	created_at   timestamptz  not null,
	updated_at   timestamptz  not null,
	constraint uk_users_username unique (username)
);

create table user_sessions
(
	id              varchar(100) not null primary key,
	user_id         varchar(26)  not null references users (id),
	expiration_time timestamptz  not null,
	created_at      timestamptz  not null
);

create index ix_user_sessions_user_id on user_sessions (user_id);

create table rooms
(
	id          varchar(26) not null primary key,
	name        varchar(60) not null,
	owner_id    varchar(26) not null references users (id),
	invite_code varchar(16) not null,
	version     integer     not null default 0,
	created_at  timestamptz not null,
	updated_at  timestamptz not null,
	constraint uk_rooms_invite_code unique (invite_code)
);

create table room_members
(
	id        varchar(26) not null primary key,
	room_id   varchar(26) not null references rooms (id),
	user_id   varchar(26) not null references users (id),
	joined_at timestamptz not null,
	constraint uk_room_members_room_user unique (room_id, user_id)
);

create index ix_room_members_user_id on room_members (user_id);

create table messages
(
	id         varchar(26)   not null primary key,
	room_id    varchar(26)   not null references rooms (id),
	sender_id  varchar(26)   not null references users (id),
	content    varchar(2000) not null,
	created_at timestamptz   not null
);

create index ix_messages_room_id_id on messages (room_id, id desc);
