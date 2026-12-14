create table permission (
                            id uuid primary key,
                            snippet_id uuid not null,
                            user_id varchar(255) not null,
                            role varchar(20) not null,
                            created_at timestamp with time zone not null,
                            unique (snippet_id, user_id)
);

create index permission_user_id_idx on permission (user_id);