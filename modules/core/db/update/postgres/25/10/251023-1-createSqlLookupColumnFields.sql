create table WFMARCHIVE_SQL_LOOKUP_COLUMN_FIELDS (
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
    SQLLOOKUPDEFINITION_ID uuid not null,
    NAME varchar(255) not null,
    FIELDTYPE varchar(50) not null,
    CAPTION varchar(255) not null,
    --
    primary key (ID)
);