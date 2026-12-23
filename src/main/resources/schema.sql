create table if not exists users (
                                     id bigserial primary key,
                                     email text not null unique,
                                     password_hash text not null,
                                     name text not null,
                                     role text not null default 'fan'
);

create table if not exists matches (
                                       id text primary key,
                                       title text not null,
                                       status text not null default 'live'
);

create table if not exists balls (
                                     match_id text not null references matches(id),
    seq bigint not null,
    cycle int not null,
    innings int not null,
    over_no int not null,
    ball_no int not null,
    batter text not null,
    bowler text not null,
    runs int not null,
    extra_type text,
    extra_runs int not null default 0,
    wicket boolean not null default false,
    commentary text,
    primary key (match_id, seq)
    );

create table if not exists predictions (
                                           id bigserial primary key,
                                           match_id text not null references matches(id),
    user_id bigint not null references users(id),
    cycle int not null,
    innings int not null,
    over_no int not null,
    bucket text not null,
    points int,
    unique (match_id, user_id, cycle, innings, over_no)
    );

create table if not exists chat_messages (
                                             id bigserial primary key,
                                             match_id text not null references matches(id),
    user_id bigint not null references users(id),
    message text not null,
    created_at timestamptz not null default now()
    );

insert into matches (id, title) values ('demo', 'Demo Match')
    on conflict (id) do nothing;