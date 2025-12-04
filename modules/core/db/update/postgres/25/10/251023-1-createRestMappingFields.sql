create table WFMARCHIVE_REST_MAPPING_FIELDS (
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
    RESTMAPPING_ID uuid not null,
    FIXED varchar(255),
    RESTFIELDS_ID uuid,
    DOCUMENTFIELD_ID uuid not null,
    --
    primary key (ID)
);