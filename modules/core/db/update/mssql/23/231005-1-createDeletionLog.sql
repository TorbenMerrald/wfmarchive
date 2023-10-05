create table WFMARCHIVE_DELETION_LOG (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DOCUMENT_TYPE_ID uniqueidentifier not null,
    MONTH_ integer,
    DELETE_BEFORE datetime2,
    COUNT_ integer,
    --
    primary key nonclustered (ID)
);