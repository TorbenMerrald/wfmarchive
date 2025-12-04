create table WFMARCHIVE_DELETION_LOG (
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
    DELETION_METHOD varchar(50),
    DOCUMENT_TYPE_ID uuid not null,
    MONTH_ integer,
    DELETE_BEFORE date,
    ACTION_ varchar(255),
    COUNT_ integer,
    --
    primary key (ID)
);