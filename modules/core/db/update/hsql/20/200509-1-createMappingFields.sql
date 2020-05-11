create table WFMARCHIVE_MAPPING_FIELDS (
    ID varchar(36) not null,
    VERSION integer not null,
    CREATE_TS timestamp,
    CREATED_BY varchar(50),
    UPDATE_TS timestamp,
    UPDATED_BY varchar(50),
    DELETE_TS timestamp,
    DELETED_BY varchar(50),
    --
    MAPPING_ID varchar(36) not null,
    XMLTAG_ID varchar(36),
    DOCUMENTFIELD_ID varchar(36) not null,
    --
    primary key (ID)
);