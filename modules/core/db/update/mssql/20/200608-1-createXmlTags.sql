create table WFMARCHIVE_XML_TAGS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    --
    XML_ID uniqueidentifier not null,
    TESTVALUE varchar(max),
    TAG varchar(255) not null,
    --
    primary key nonclustered (ID)
);