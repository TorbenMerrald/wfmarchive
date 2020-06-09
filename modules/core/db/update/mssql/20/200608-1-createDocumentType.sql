create table WFMARCHIVE_DOCUMENT_TYPE (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    --
    NAME varchar(255) not null,
    POSTPROCESSING varchar(255),
    DATABASE_ID uniqueidentifier not null,
    DESCRIPTION varchar(255),
    --
    primary key nonclustered (ID)
);