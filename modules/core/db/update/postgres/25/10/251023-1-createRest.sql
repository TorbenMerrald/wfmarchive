create table WFMARCHIVE_REST (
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
    DECIMAL_FORMAT varchar(50) not null,
    DATE_FORMAT varchar(50) not null,
    ARRAY_FORMAT varchar(50),
    --
    primary key (ID)
);