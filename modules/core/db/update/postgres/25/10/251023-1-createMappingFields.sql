create table WFMARCHIVE_MAPPING_FIELDS (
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
    MAPPING_ID uuid not null,
    FIXED varchar(255),
    XMLTAG_ID uuid,
    DOCUMENTFIELD_ID uuid not null,
    --
    primary key (ID)
);