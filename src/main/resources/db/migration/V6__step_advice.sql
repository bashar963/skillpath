-- Claude's advice for one step of a profile's path (D14): what to focus on and how many hours,
-- already checked against the fixed rule's bounds. Kept per profile and skill, so advice stays
-- the same while the user works through the path, and only new steps need Claude.
create table step_advice (
    profile_id bigint                   not null references profile (id) on delete cascade,
    skill_id   integer                  not null,
    focus      varchar(500)             not null,
    hours      integer                  not null,
    model      varchar(100)             not null,
    created_at timestamp with time zone not null,
    primary key (profile_id, skill_id)
);
