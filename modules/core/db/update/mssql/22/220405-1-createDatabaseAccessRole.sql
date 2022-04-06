create table WFMARCHIVE_DATABASE_ACCESS_ROLE (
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
    DATABASE_ID uniqueidentifier not null,
    ROLE_ID uniqueidentifier not null,
    --
    primary key nonclustered (ID)
);