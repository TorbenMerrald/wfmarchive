create table WFMARCHIVE_MAPPING (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    --
    DATABASE_ID uniqueidentifier not null,
    NAME varchar(255) not null,
    XML_ID uniqueidentifier not null,
    DOCUMENTTYPE_ID uniqueidentifier not null,
    --
    primary key nonclustered (ID)
);