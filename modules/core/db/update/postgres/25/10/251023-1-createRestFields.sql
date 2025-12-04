create table WFMARCHIVE_REST_FIELDS (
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
    FIELD varchar(255) not null,
    TESTVALUE varchar(255),
    REST_ID uuid not null,
    --
    primary key (ID)
);