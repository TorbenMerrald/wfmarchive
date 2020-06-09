create table WFMARCHIVE_DOCUMENT_FIELDS (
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
    NAME varchar(255) not null,
    FIELDTYPE varchar(50) not null,
    REQUIRED tinyint,
    --
    primary key nonclustered (ID)
);