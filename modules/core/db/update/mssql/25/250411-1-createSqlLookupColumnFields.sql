create table WFMARCHIVE_SQL_LOOKUP_COLUMN_FIELDS (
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
    SQLLOOKUPDEFINITION_ID uniqueidentifier not null,
    NAME varchar(255) not null,
    TYPE_ varchar(255) not null,
    CAPTION varchar(255) not null,
    --
    primary key nonclustered (ID)
);