create table WFMARCHIVE_ARCHIVING_EVENTS (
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
    FOLDERTYPE_ID uuid not null,
    KEYFIELD_ID uuid,
    ISARRAY boolean,
    DESCFIELD_ID uuid,
    ORGFIELD_ID uuid,
    --
    primary key (ID)
);