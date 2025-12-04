create table WFMARCHIVE_SQL_LOOKUP_DEFINITION (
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
    NAME varchar(255) not null,
    DATABASE_ID uuid not null,
    DESCRIPTION varchar(255),
    SQL_QUERY varchar(255) not null,
    RETURN_COLUMN varchar(255) not null,
    COLUMN_HEADER varchar(255),
    --
    primary key (ID)
);