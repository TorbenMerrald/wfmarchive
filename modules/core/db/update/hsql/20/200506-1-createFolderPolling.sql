create table WFMARCHIVE_FOLDER_POLLING (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    NAME varchar(255),
    ENABLED boolean not null,
    FROM_FOLDER varchar(255) not null,
    TO_FOLDER varchar(255) not null,
    --
    primary key (ID)
);