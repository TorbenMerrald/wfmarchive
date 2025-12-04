create table WFMARCHIVE_DOCUMENT_TYPE (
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
    NAME varchar(255) not null,
    POSTPROCESSING varchar(255),
    DATABASE_ID uuid not null,
    DESCRIPTION varchar(255),
    DEMOFILE_ID uuid,
    ENABLED boolean,
    SECURED boolean,
    MANUAL boolean,
    DELETEOLDDOCS boolean,
    DELETEAFTERMONTHS integer,
    DELETEMETHOD varchar(50),
    --
    primary key (ID)
);