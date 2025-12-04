create table WFMARCHIVE_DOCUMENT_FIELDS (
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
    NAME varchar(255) not null,
    DESCRIPTION varchar(255),
    FIELDTYPE varchar(50) not null,
    REQUIRED boolean,
    MANUAL boolean,
    MANUALSORT integer,
    ISARRAY boolean,
    FIELDVALIDATIONSCRIPT_ID uuid,
    SQL_LOOKUP_DEFINITION_ID uuid,
    --
    primary key (ID)
);