-- Progress (D13): the path a user accepted, and the steps they marked done. The path itself is
-- computed on every request; the plan is a copy kept only to say how the path has changed since.
create table progress_plan (
    profile_id     bigint                   primary key references profile (id) on delete cascade,
    hours_per_week integer                  not null,
    accepted_at    timestamp with time zone not null
);

create table progress_plan_step (
    profile_id bigint  not null references progress_plan (profile_id) on delete cascade,
    step_index integer not null,
    skill_id   integer not null,
    hours      integer not null,
    primary key (profile_id, step_index)
);

-- previous_level/previous_years: the profile's rating of the skill before the step was marked
-- done (null if it had none), so undoing the step can put it back.
create table progress_completion (
    profile_id     bigint                   not null references profile (id) on delete cascade,
    skill_id       integer                  not null,
    hours          integer                  not null,
    completed_at   timestamp with time zone not null,
    previous_level varchar(20),
    previous_years integer,
    primary key (profile_id, skill_id)
);
