create table WFMARCHIVE_DOCUMENTS_FOR_DELETION (
    ID uuid,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    VERSION integer not null,
    --
    TENANT_ID varchar(255),
    DATABASE_ID uuid,
    DOCUMENT_ID varchar(255) not null,
    SORT_DATE date not null,
    DOCUMENT_TYPE varchar(255) not null,
    META_DATA text,
    DELETION_TYPE integer not null,
    --
    primary key (ID)
);