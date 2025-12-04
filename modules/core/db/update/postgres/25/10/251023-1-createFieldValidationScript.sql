create table WFMARCHIVE_FIELD_VALIDATION_SCRIPT (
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
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    SCRIPT text,
    PREFILL_SCRIPT text,
    --
    primary key (ID)
);