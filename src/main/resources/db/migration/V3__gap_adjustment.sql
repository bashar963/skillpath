-- Skills a user added to or removed from their gap (D11). One row per skill: the latest choice wins.
create table gap_adjustment (
    profile_id bigint      not null references profile (id) on delete cascade,
    skill_id   integer     not null,
    action     varchar(10) not null,  -- ADD or REMOVE
    primary key (profile_id, skill_id)
);
