create table WFMARCHIVE_FOLDER_KEYS (
    ID uuid,
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    VERSION integer not null,
    --
    TENANT_ID varchar(255),
    FOLDERTYPE_ID uuid not null,
    ORGANIZATION_ID uuid,
    KEY_ varchar(255) not null,
    DESCRIPTION varchar(255),
    --
    primary key (ID)
);