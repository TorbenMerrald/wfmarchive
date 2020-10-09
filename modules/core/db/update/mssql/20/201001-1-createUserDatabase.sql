create table WFMARCHIVE_USER_DATABASE (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    --
    USER_ID uniqueidentifier not null,
    DATABASE_ID uniqueidentifier not null,
    --
    primary key nonclustered (ID)
);