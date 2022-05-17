create table WFMARCHIVE_REST (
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
    NAME varchar(255) not null,
    DATABASE_ID uniqueidentifier not null,
    DESCRIPTION varchar(255),
    DECIMAL_FORMAT varchar(50) not null,
    DATE_FORMAT varchar(50) not null,
    --
    primary key nonclustered (ID)
);