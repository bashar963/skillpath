-- Claude's reading of a role or project goal (D14), kept so the gap stays the same between
-- requests and Claude is asked once per goal. Keyed by a hash of the goal's type and normalised
-- text, so profiles with the same goal share it. Skill ids are checked against the graph on use.
create table goal_interpretation (
    goal_key    varchar(64)              primary key,
    goal_text   varchar(2000)            not null,
    summary     varchar(1000)            not null,
    model       varchar(100)             not null,
    created_at  timestamp with time zone not null
);

create table goal_interpretation_skill (
    goal_key    varchar(64)   not null references goal_interpretation (goal_key) on delete cascade,
    skill_index integer       not null,
    skill_id    integer       not null,
    reason      varchar(500)  not null,
    primary key (goal_key, skill_index)
);
