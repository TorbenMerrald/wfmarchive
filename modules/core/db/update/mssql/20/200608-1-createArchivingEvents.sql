create table WFMARCHIVE_ARCHIVING_EVENTS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    --
    DOCUMENTTYPE_ID uniqueidentifier not null,
    FOLDERTYPE_ID uniqueidentifier not null,
    KEYFIELD_ID uniqueidentifier not null,
    DESCFIELD_ID uniqueidentifier not null,
    --
    primary key nonclustered (ID)
);