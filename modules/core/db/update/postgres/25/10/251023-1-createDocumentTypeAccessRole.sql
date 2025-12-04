create table WFMARCHIVE_DOCUMENT_TYPE_ACCESS_ROLE (
    ID uuid,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    TENANT_ID varchar(255),
    --
    DOCUMENTTYPE_ID uuid not null,
    ROLE_ID uuid not null,
    --
    primary key (ID)
);