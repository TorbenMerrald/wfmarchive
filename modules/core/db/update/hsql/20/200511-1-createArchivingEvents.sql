create table WFMARCHIVE_ARCHIVING_EVENTS (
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
    CABINET_ID varchar(36) not null,
    KEYFIELD_ID varchar(36) not null,
    DESCFIELD_ID varchar(36) not null,
    --
    primary key (ID)
);