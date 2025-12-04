create table WFMARCHIVE_XML_TAGS (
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
    XML_ID uuid not null,
    TESTVALUE text,
    TAG varchar(255) not null,
    --
    primary key (ID)
);