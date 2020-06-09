create table WFMARCHIVE_MAPPING_FIELDS (
    ID uniqueidentifier,
    VERSION integer not null,
    CREATE_TS datetime2,
    CREATED_BY varchar(50),
    UPDATE_TS datetime2,
    UPDATED_BY varchar(50),
    DELETE_TS datetime2,
    DELETED_BY varchar(50),
    --
    MAPPING_ID uniqueidentifier not null,
    FIXED varchar(255),
    XMLTAG_ID uniqueidentifier,
    DOCUMENTFIELD_ID uniqueidentifier not null,
    --
    primary key nonclustered (ID)
);