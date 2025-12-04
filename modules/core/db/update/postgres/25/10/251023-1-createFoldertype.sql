create table WFMARCHIVE_FOLDERTYPE (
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
    DATABASE_ID uuid not null,
    DISPLAYINFOLDER boolean,
    NAME varchar(255) not null,
    SORT varchar(50) not null,
    CAPTIONKEY varchar(255),
    CAPTIONDESCRIPTION varchar(255),
    DESCRIPTION varchar(255),
    URLSEARCH text,
    --
    primary key (ID)
);