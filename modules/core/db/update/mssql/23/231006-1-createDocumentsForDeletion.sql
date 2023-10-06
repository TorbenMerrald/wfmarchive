create table WFMARCHIVE_DOCUMENTS_FOR_DELETION (
    ID uniqueidentifier,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    VERSION integer not null,
    --
    TENANT_ID varchar(255),
    DATABASE_ID uniqueidentifier,
    DOCUMENT_ID varchar(255) not null,
    SORT_DATE datetime2 not null,
    DOCUMENT_TYPE varchar(255) not null,
    META_DATA varchar(max),
    DELETION_TYPE integer not null,
    --
    primary key nonclustered (ID)
);