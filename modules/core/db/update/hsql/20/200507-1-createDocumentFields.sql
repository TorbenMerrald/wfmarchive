create table WFMARCHIVE_DOCUMENT_FIELDS (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    DOCUMENTTYPE_ID varchar(36) not null,
    NAME varchar(255) not null,
    FIELDTYPE varchar(50) not null,
    REQUIRED boolean,
    --
    primary key (ID)
);