-- Skills users add on top of the challenge catalog (skills.json). Catalog ids stay below 100000.
create sequence custom_skill_seq start with 100000 increment by 1;

create table custom_skill (
    id        integer      not null primary key,
    name      varchar(100) not null unique,
    parent_id integer      -- no foreign key: the parent is usually a catalog skill, which lives in skills.json
);
