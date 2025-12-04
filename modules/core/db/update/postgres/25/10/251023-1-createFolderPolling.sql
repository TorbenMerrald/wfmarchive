create table WFMARCHIVE_FOLDER_POLLING (
    ID uuid,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DATABASE_ID uuid not null,
    NAME varchar(255),
    MAPPING_ID uuid not null,
    ENABLED boolean not null,
    FROM_FOLDER varchar(255) not null,
    --
    primary key (ID)
);